package vn.botnhacviec.team.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.team.constants.TeamMessages;
import vn.botnhacviec.team.domain.ShareLink;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.dto.MyTask;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.team.repository.ShareLinkRepository;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.team.repository.WorkspaceChatRepository;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class TeamServiceImpl implements TeamService {

    /** Nhắc người được giao trước hạn: 1 ngày và 2 giờ. */
    public static final List<Duration> REMIND_BEFORE = List.of(Duration.ofDays(1), Duration.ofHours(2));
    public static final Duration SHARE_TTL = Duration.ofDays(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    @org.springframework.beans.factory.annotation.Autowired
    private vn.botnhacviec.team.repository.TaskHistoryRepository history;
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

    public TeamServiceImpl(WorkspaceRepository workspaces, WorkspaceMemberRepository members, WorkspaceChatRepository chats,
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

    @Override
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
            ws = workspaces.save(new Workspace(Workspace.Type.GROUP, title == null ? TeamMessages.NHOM : title,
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

    @Override
    @Transactional
    public void deactivate(Channel channel, String chatId) {
        chats.findByChannelAndExternalChatId(channel, chatId).ifPresent(c -> c.setActive(false));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkspaceChat> chatOf(Long workspaceId) {
        return chats.findFirstByWorkspaceIdAndActiveTrueOrderByIdAsc(workspaceId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Workspace> workspace(Long id) {
        return workspaces.findById(id);
    }

    @Override
    @Transactional
    public TaskAssignment assign(Workspace ws, AppUser actor, AppUser assignee, String title, Instant deadline) {
        Instant now = time.now();
        ensureMember(ws.getId(), assignee.getId(), WorkspaceMember.Role.MEMBER, now);
        Task t = tasks.save(new Task(ws.getId(), truncate(title), assignee.getId(), actor.getId(), deadline, now));
        history.record(t.getId(),actor.getId(),now,"-",deadline==null?t.getStatus():deadline);
        return new TaskAssignment(t, scheduleTask(ws,t,now));
    }

    @Override
    @Transactional
    public Optional<Task> reschedule(Workspace ws,AppUser actor,long id,Instant expected,Instant deadline) {
        var t=tasks.lockTask(id).filter(task->task.getWorkspaceId().equals(ws.getId())).orElse(null);
        var member=members.findByWorkspaceIdAndUserId(ws.getId(),actor.getId()).orElse(null);
        if(t==null || member==null || t.getStatus()!=Task.Status.TODO || t.getAssigneeId()==null ||
                !deadline.isAfter(time.now()) || !java.util.Objects.equals(expected,t.getDeadline()) ||
                (!actor.getId().equals(t.getCreatedBy()) && member.getRole()!=WorkspaceMember.Role.ADMIN &&
                        member.getRole()!=WorkspaceMember.Role.OWNER)) return Optional.empty();
        reminders.updateStatusForTask(id,Reminder.Status.PENDING,Reminder.Status.CANCELLED);
        history.record(id,actor.getId(),time.now(),t.getDeadline(),deadline);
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
            String content = TeamMessages.NHOM_2.formatted(t.getTitle(), ws.getName());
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

    @Override
    @Transactional
    public ChangeOutcome complete(long taskId, AppUser actor, Long workspaceId) {
        return change(taskId, actor, workspaceId, true);
    }

    @Override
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
        history.record(t.getId(),actor.getId(),time.now(),Task.Status.TODO,t.getStatus());
        return new ChangeOutcome.Ok(t);
    }

    @Override
    @Transactional(readOnly = true)
    public TeamProgress progress(Long workspaceId) {
        Instant now = time.now();
        Workspace ws = workspaces.findById(workspaceId).orElseThrow();
        return new TeamProgress(ws,
                tasks.findByWorkspaceIdAndStatusOrderByDeadlineAscIdAsc(workspaceId, Task.Status.TODO),
                tasks.findByWorkspaceIdAndStatusAndDoneAtAfterOrderByDoneAtDesc(workspaceId, Task.Status.DONE,
                        now.minus(Duration.ofDays(7))),
                now);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyTask> openTasksOf(Long userId) {
        List<MyTask> out = new ArrayList<>();
        for (Task t : tasks.findByAssigneeIdAndStatusOrderByDeadlineAscIdAsc(userId, Task.Status.TODO)) {
            out.add(new MyTask(t, workspaces.findById(t.getWorkspaceId()).map(Workspace::getName).orElse("?")));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public String nameOf(Long userId) {
        if (userId == null) {
            return TeamMessages.CHUA_GIAO;
        }
        String display = users.findById(userId).map(AppUser::getDisplayName).orElse(null);
        return accounts.findByUserIdOrderByPrimaryDescIdAsc(userId).stream()
                .filter(a -> a.getUsername() != null).findFirst()
                .map(a -> a.mention(display))
                .orElse(display == null || display.isBlank() ? TeamMessages.NGUOI_DUNG.formatted(userId) : display);
    }

    @Override
    @Transactional
    public ShareLink createShareLink(Long workspaceId, Long userId) {
        byte[] b = new byte[24];
        RANDOM.nextBytes(b);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        Instant now = time.now();
        return shares.save(new ShareLink(token, workspaceId, userId, now.plus(SHARE_TTL), now));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TeamProgress> progressByToken(String token) {
        return shares.findById(token)
                .filter(s -> s.getExpiresAt().isAfter(time.now()))
                .map(s -> progress(s.getWorkspaceId()));
    }

    @Override
    public String shareUrl(ShareLink link) {
        return props.baseUrl().replaceAll("/+$", "") + "/p/" + link.getToken();
    }

    private static String truncate(String s) {
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
