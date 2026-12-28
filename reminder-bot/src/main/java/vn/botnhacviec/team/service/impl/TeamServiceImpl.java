package vn.botnhacviec.team.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.team.service.TaskChangeService;
import vn.botnhacviec.team.service.GroupMembershipService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.team.constants.TeamMessages;
import vn.botnhacviec.team.domain.ShareLink;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.dto.MyTask;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.team.repository.ShareLinkRepository;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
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

    public static final Duration SHARE_TTL = Duration.ofDays(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final WorkspaceRepository workspaces;
    private final TaskRepository tasks;
    private final ShareLinkRepository shares;
    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final TimeProvider time;
    private final AppProperties props;
    private final GroupMembershipService membership;
    private final TaskChangeService changes;

    public TeamServiceImpl(WorkspaceRepository workspaces, TaskRepository tasks, ShareLinkRepository shares, AppUserRepository users,
            ChannelAccountRepository accounts, TimeProvider time,
                       AppProperties props, GroupMembershipService membership, TaskChangeService changes) {
        this.changes = changes;
        this.membership = membership;
        this.workspaces = workspaces;
        this.tasks = tasks;
        this.shares = shares;
        this.users = users;
        this.accounts = accounts;
        this.time = time;
        this.props = props;
    }

    @Override
    @Transactional
    public Workspace ensureGroup(Channel channel, String chatId, String title, AppUser actor) {
        return membership.ensureGroup(channel, chatId, title, actor);
    }

    @Override
    @Transactional
    public void deactivate(Channel channel, String chatId) {
        membership.deactivate(channel, chatId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkspaceChat> chatOf(Long workspaceId) {
        return membership.chatOf(workspaceId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Workspace> workspace(Long id) {
        return workspaces.findById(id);
    }

    @Override
    @Transactional
    public TaskAssignment assign(Workspace ws, AppUser actor, AppUser assignee, String title, Instant deadline) {
        return changes.assign(ws, actor, assignee, title, deadline);
    }

    @Override
    @Transactional
    public Optional<Task> reschedule(Workspace ws,AppUser actor,long id,Instant expected,Instant deadline) {
        return changes.reschedule(ws, actor, id, expected, deadline);
    }

    @Override
    @Transactional
    public ChangeOutcome complete(long taskId, AppUser actor, Long workspaceId) {
        return changes.change(taskId, actor, workspaceId, true);
    }

    @Override
    @Transactional
    public ChangeOutcome cancel(long taskId, AppUser actor, Long workspaceId) {
        return changes.change(taskId, actor, workspaceId, false);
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

}
