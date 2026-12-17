package vn.botnhacviec.team;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.reminder.Reminder;
import vn.botnhacviec.reminder.ReminderRepository;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.user.AppUserRepository;
import vn.botnhacviec.user.ChannelAccount;
import vn.botnhacviec.user.ChannelAccountRepository;
import vn.botnhacviec.user.Workspace;
import vn.botnhacviec.user.WorkspaceMember;
import vn.botnhacviec.user.WorkspaceMemberRepository;
import vn.botnhacviec.user.WorkspaceRepository;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/** Nghiệp vụ nhóm: tạo nhóm, giao việc, hoàn thành, tiến độ, link chia sẻ. */
@Service
public class TeamService {

    /** Nhắc người được giao trước hạn: 1 ngày và 2 giờ. */
    static final List<Duration> REMIND_BEFORE = List.of(Duration.ofDays(1), Duration.ofHours(2));
    static final Duration SHARE_TTL = Duration.ofDays(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final WorkspaceChatRepository chats;
    private final TaskRepository tasks;
    private final ShareLinkRepository shares;
    private final ReminderRepository reminders;
    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final TimeProvider time;
    private final AppProperties props;

    public TeamService(WorkspaceRepository workspaces, WorkspaceMemberRepository members, WorkspaceChatRepository chats,
                       TaskRepository tasks, ShareLinkRepository shares, ReminderRepository reminders,
                       AppUserRepository users, ChannelAccountRepository accounts, TimeProvider time,
                       AppProperties props) {
        this.workspaces = workspaces;
        this.members = members;
        this.chats = chats;
        this.tasks = tasks;
        this.shares = shares;
        this.reminders = reminders;
        this.users = users;
        this.accounts = accounts;
        this.time = time;
        this.props = props;
    }

    // ------------------------------------------------------------------ nhóm

    /** Tìm (hoặc tạo) workspace nhóm cho nhóm chat này; người nhắn trở thành thành viên. */
    @Transactional
    public Workspace ensureGroup(Channel channel, String chatId, String title, AppUser actor) {
        Instant now = time.now();
        Optional<WorkspaceChat> existing = chats.findByChannelAndExternalChatId(channel, chatId);
        Workspace ws;
        if (existing.isPresent()) {
            WorkspaceChat wc = existing.get();
            wc.setActive(true);
            if (title != null && !title.equals(wc.getTitle())) {
                wc.setTitle(title);
            }
            ws = workspaces.findById(wc.getWorkspaceId()).orElseThrow();
            ws.rename(title);
            ensureMember(ws.getId(), actor.getId(), WorkspaceMember.Role.MEMBER, now);
        } else {
            ws = workspaces.save(new Workspace(Workspace.Type.GROUP, title == null ? "Nhóm" : title,
                    actor.getId(), props.defaultTimezone(), now));
            chats.save(new WorkspaceChat(ws.getId(), channel, chatId, title, now));
            members.save(new WorkspaceMember(ws.getId(), actor.getId(), WorkspaceMember.Role.OWNER, now));
        }
        return ws;
    }

    @Transactional
    public void ensureMember(Long workspaceId, Long userId, WorkspaceMember.Role role, Instant now) {
        if (members.findByWorkspaceIdAndUserId(workspaceId, userId).isEmpty()) {
            members.save(new WorkspaceMember(workspaceId, userId, role, now));
        }
    }

    @Transactional
    public void deactivate(Channel channel, String chatId) {
        chats.findByChannelAndExternalChatId(channel, chatId).ifPresent(c -> c.setActive(false));
    }

    @Transactional(readOnly = true)
    public Optional<WorkspaceChat> chatOf(Long workspaceId) {
        return chats.findFirstByWorkspaceIdAndActiveTrueOrderByIdAsc(workspaceId);
    }

    @Transactional(readOnly = true)
    public Optional<Workspace> workspace(Long id) {
        return workspaces.findById(id);
    }

    // ------------------------------------------------------------------ giao việc

    public record Assigned(Task task, int reminders) {
    }

    /** Giao việc và tạo sẵn các nhắc trước hạn cho người được giao. */
    @Transactional
    public Assigned assign(Workspace ws, AppUser actor, AppUser assignee, String title, Instant deadline) {
        Instant now = time.now();
        ensureMember(ws.getId(), assignee.getId(), WorkspaceMember.Role.MEMBER, now);
        Task t = tasks.save(new Task(ws.getId(), truncate(title), assignee.getId(), actor.getId(), deadline, now));
        return new Assigned(t, scheduleTask(ws,t,now));
    }

    @Transactional
    public Optional<Task> reschedule(Workspace ws,AppUser actor,long id,Instant expected,Instant deadline) {
        var t=tasks.lockTask(id).filter(task->task.getWorkspaceId().equals(ws.getId())).orElse(null);
        var member=members.findByWorkspaceIdAndUserId(ws.getId(),actor.getId()).orElse(null);
        if(t==null || member==null || t.getStatus()!=Task.Status.TODO || t.getAssigneeId()==null ||
                !deadline.isAfter(time.now()) || !java.util.Objects.equals(expected,t.getDeadline()) ||
                (!actor.getId().equals(t.getCreatedBy()) && member.getRole()!=WorkspaceMember.Role.ADMIN &&
                        member.getRole()!=WorkspaceMember.Role.OWNER)) return Optional.empty();
        reminders.updateStatusForTask(id,Reminder.Status.PENDING,Reminder.Status.CANCELLED);
        t.reschedule(deadline);
        scheduleTask(ws,t,time.now());
        return Optional.of(t);
    }

    private int scheduleTask(Workspace ws,Task t,Instant now) {
        Instant deadline=t.getDeadline();
        int count = 0;
        if (deadline != null) {
            Long target = accounts.findByUserIdOrderByPrimaryDescIdAsc(t.getAssigneeId()).stream()
                    .findFirst().map(ChannelAccount::getId).orElse(null);
            String content = t.getTitle() + " (nhóm " + ws.getName() + ")";
            for (Duration before : REMIND_BEFORE) {
                Instant fire = deadline.minus(before);
                if (fire.isAfter(now)) {
                    reminders.save(Reminder.forTask(ws.getId(), t.getAssigneeId(), target, content, deadline, fire,
                            (int) before.toMinutes(), t.getId(), now));
                    count++;
                }
            }
        }
        return count;
    }

    public sealed interface ChangeOutcome {
        record Ok(Task task) implements ChangeOutcome {
        }

        record NotFound() implements ChangeOutcome {
        }

        record Forbidden() implements ChangeOutcome {
        }

        record AlreadyClosed(Task task) implements ChangeOutcome {
        }
    }

    /**
     * Đánh dấu xong. Người được giao, người giao, chủ/quản trị nhóm mới được làm.
     *
     * @param workspaceId nếu khác null: việc phải thuộc nhóm này (lệnh gõ trong nhóm)
     */
    @Transactional
    public ChangeOutcome complete(long taskId, AppUser actor, Long workspaceId) {
        return change(taskId, actor, workspaceId, true);
    }

    /** Hủy việc. Chỉ người giao hoặc chủ/quản trị nhóm. */
    @Transactional
    public ChangeOutcome cancel(long taskId, AppUser actor, Long workspaceId) {
        return change(taskId, actor, workspaceId, false);
    }

    private ChangeOutcome change(long taskId, AppUser actor, Long workspaceId, boolean done) {
        Optional<Task> found = tasks.lockTask(taskId)
                .filter(t -> workspaceId == null || t.getWorkspaceId().equals(workspaceId));
        if (found.isEmpty()) {
            return new ChangeOutcome.NotFound();
        }
        Task t = found.get();
        boolean admin = members.findByWorkspaceIdAndUserId(t.getWorkspaceId(), actor.getId())
                .map(m -> m.getRole() == WorkspaceMember.Role.OWNER || m.getRole() == WorkspaceMember.Role.ADMIN)
                .orElse(false);
        boolean allowed = admin || actor.getId().equals(t.getCreatedBy())
                || done && actor.getId().equals(t.getAssigneeId());
        if (!allowed) {
            return new ChangeOutcome.Forbidden();
        }
        if (t.getStatus() != Task.Status.TODO) {
            return new ChangeOutcome.AlreadyClosed(t);
        }
        if (done) {
            t.complete(time.now());
        } else {
            t.cancel();
        }
        reminders.updateStatusForTask(t.getId(), Reminder.Status.PENDING, Reminder.Status.CANCELLED);
        return new ChangeOutcome.Ok(t);
    }

    // ------------------------------------------------------------------ xem

    public record Progress(Workspace workspace, List<Task> open, List<Task> recentlyDone, Instant now) {
        public long overdue() {
            return open.stream().filter(t -> t.isOverdue(now)).count();
        }
    }

    @Transactional(readOnly = true)
    public Progress progress(Long workspaceId) {
        Instant now = time.now();
        Workspace ws = workspaces.findById(workspaceId).orElseThrow();
        return new Progress(ws,
                tasks.findByWorkspaceIdAndStatusOrderByDeadlineAscIdAsc(workspaceId, Task.Status.TODO),
                tasks.findByWorkspaceIdAndStatusAndDoneAtAfterOrderByDoneAtDesc(workspaceId, Task.Status.DONE,
                        now.minus(Duration.ofDays(7))),
                now);
    }

    public record MyTask(Task task, String workspaceName) {
    }

    @Transactional(readOnly = true)
    public List<MyTask> openTasksOf(Long userId) {
        List<MyTask> out = new ArrayList<>();
        for (Task t : tasks.findByAssigneeIdAndStatusOrderByDeadlineAscIdAsc(userId, Task.Status.TODO)) {
            out.add(new MyTask(t, workspaces.findById(t.getWorkspaceId()).map(Workspace::getName).orElse("?")));
        }
        return out;
    }

    /** Tên để hiển thị trong nhóm: "@username" nếu có, không thì tên hiển thị. */
    @Transactional(readOnly = true)
    public String nameOf(Long userId) {
        if (userId == null) {
            return "chưa giao";
        }
        String display = users.findById(userId).map(AppUser::getDisplayName).orElse(null);
        return accounts.findByUserIdOrderByPrimaryDescIdAsc(userId).stream()
                .filter(a -> a.getUsername() != null).findFirst()
                .map(a -> a.mention(display))
                .orElse(display == null || display.isBlank() ? "Người dùng #" + userId : display);
    }

    // ------------------------------------------------------------------ chia sẻ

    @Transactional
    public ShareLink createShareLink(Long workspaceId, Long userId) {
        byte[] b = new byte[24];
        RANDOM.nextBytes(b);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        Instant now = time.now();
        return shares.save(new ShareLink(token, workspaceId, userId, now.plus(SHARE_TTL), now));
    }

    @Transactional(readOnly = true)
    public Optional<Progress> progressByToken(String token) {
        return shares.findById(token)
                .filter(s -> s.getExpiresAt().isAfter(time.now()))
                .map(s -> progress(s.getWorkspaceId()));
    }

    public String shareUrl(ShareLink link) {
        return props.baseUrl().replaceAll("/+$", "") + "/p/" + link.getToken();
    }

    private static String truncate(String s) {
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
