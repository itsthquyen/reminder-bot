package vn.botnhacviec.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.MessageSender;
import vn.botnhacviec.team.Task;
import vn.botnhacviec.team.TaskRepository;
import vn.botnhacviec.team.TeamNotifier;
import vn.botnhacviec.team.TeamReplies;
import vn.botnhacviec.team.TeamService;
import vn.botnhacviec.team.WorkspaceChat;
import vn.botnhacviec.team.WorkspaceChatRepository;
import vn.botnhacviec.user.ChannelAccount;
import vn.botnhacviec.user.ChannelAccountRepository;
import vn.botnhacviec.user.Workspace;
import vn.botnhacviec.user.WorkspaceRepository;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

/** Việc định kỳ của chế độ nhóm: báo trễ hạn, tổng kết tuần (tối Chủ nhật). Chạy mỗi phút. */
@Component
public class TeamJobs {

    private static final Logger log = LoggerFactory.getLogger(TeamJobs.class);
    static final LocalTime WEEKLY_AT = LocalTime.of(20, 0);

    private final TaskRepository tasks;
    private final WorkspaceChatRepository chats;
    private final WorkspaceRepository workspaces;
    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final MessageSender sender;
    private final TeamService team;
    private final TeamNotifier notifier;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final vn.botnhacviec.web.AccountGuard guard;

    public TeamJobs(TaskRepository tasks, WorkspaceChatRepository chats, WorkspaceRepository workspaces,
                    ChannelAccountRepository accounts, ChannelRegistry channels, MessageSender sender,
                    TeamService team, TeamNotifier notifier, TimeProvider time, TransactionTemplate tx,
                    vn.botnhacviec.web.AccountGuard guard) {
        this.guard = guard;
        this.tasks = tasks;
        this.chats = chats;
        this.workspaces = workspaces;
        this.accounts = accounts;
        this.channels = channels;
        this.sender = sender;
        this.team = team;
        this.notifier = notifier;
        this.time = time;
        this.tx = tx;
    }

    public void run() {
        try {
            notifyOverdue();
        } catch (RuntimeException e) {
            log.error("Lỗi báo trễ hạn", e);
        }
        try {
            weeklySummaries();
        } catch (RuntimeException e) {
            log.error("Lỗi tổng kết tuần", e);
        }
    }

    /** Báo một lần cho mỗi việc vừa quá hạn: vào nhóm + nhắn riêng người được giao. */
    public int notifyOverdue() {
        Instant now = time.now();
        List<Task> overdue = tx.execute(s -> {
            List<Task> list = tasks.findNewlyOverdue(Task.Status.TODO, now);
            list.forEach(t -> t.markOverdueNotified(now));
            return list;
        });
        for (Task t : overdue) {
            Workspace ws = workspaces.findById(t.getWorkspaceId()).orElseThrow();
            LocalDate today = time.nowIn(ws.zone()).toLocalDate();
            OutgoingMessage m = TeamReplies.overdue(t, team.nameOf(t.getAssigneeId()), ws.zone(), today);
            notifier.sendToGroup(ws.getId(), m);
            if (t.getAssigneeId() != null) {
                dm(t.getAssigneeId(), m, now);
            }
        }
        return overdue.size();
    }

    /** Tối Chủ nhật từ 20:00 (giờ của nhóm): gửi tổng kết tuần, mỗi tuần một lần. */
    public int weeklySummaries() {
        int sent = 0;
        for (WorkspaceChat chat : chats.findByActiveTrue()) {
            Workspace ws = workspaces.findById(chat.getWorkspaceId()).orElse(null);
            if (ws == null) {
                continue;
            }
            LocalDateTime local = time.nowIn(ws.zone());
            LocalDate today = local.toLocalDate();
            if (today.getDayOfWeek() != DayOfWeek.SUNDAY || local.toLocalTime().isBefore(WEEKLY_AT)
                    || today.equals(ws.getLastWeeklyOn())) {
                continue;
            }
            tx.executeWithoutResult(s -> workspaces.findById(ws.getId()).ifPresent(w -> w.setLastWeeklyOn(today)));
            Instant monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(ws.zone()).toInstant();
            List<Task> done = tasks.findByWorkspaceIdAndStatusAndDoneAtAfterOrderByDoneAtDesc(ws.getId(),
                    Task.Status.DONE, monday);
            TeamService.Progress p = team.progress(ws.getId());
            if (done.isEmpty() && p.open().isEmpty()) {
                continue;
            }
            if (notifier.sendToGroup(ws.getId(), TeamReplies.weekly(ws.getName(), done, p, team::nameOf))) {
                sent++;
            }
        }
        return sent;
    }

    private void dm(Long userId, OutgoingMessage m, Instant now) {
        for (ChannelAccount acc : accounts.findByUserIdOrderByPrimaryDescIdAsc(userId)) {
            if (guard.chatLocked(acc.getId())) continue;
            Optional<ChannelAdapter> a = channels.get(acc.getChannel());
            if (a.isPresent() && a.get().canSendNow(acc, now)) {
                try {
                    sender.send(a.get(), acc.getExternalChatId(), acc.getId(), m);
                    return;
                } catch (RuntimeException e) {
                    log.warn("Nhắn riêng báo trễ hạn lỗi: {}", e.getMessage());
                }
            }
        }
    }
}
