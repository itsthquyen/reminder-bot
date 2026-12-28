package vn.botnhacviec.team.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.team.repository.WorkspaceChatRepository;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.service.TeamSummaryService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

@Service
public class TeamSummaryServiceImpl implements TeamSummaryService {

    private static final Logger log = LoggerFactory.getLogger(TeamSummaryServiceImpl.class);
    public static final LocalTime WEEKLY_AT = LocalTime.of(20, 0);

    private final TaskRepository tasks;
    private final WorkspaceChatRepository chats;
    private final WorkspaceRepository workspaces;
    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final MessageSendingService sender;
    private final TeamService team;
    private final TeamNotificationService notifier;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final AccountGuardService guard;

    public TeamSummaryServiceImpl(TaskRepository tasks, WorkspaceChatRepository chats, WorkspaceRepository workspaces,
                    ChannelAccountRepository accounts, ChannelRegistry channels, MessageSendingService sender,
                    TeamService team, TeamNotificationService notifier, TimeProvider time, TransactionTemplate tx,
                    AccountGuardService guard) {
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

    @Override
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

    @Override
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
            OutgoingMessage m = TeamReplyBuilder.overdue(t, team.nameOf(t.getAssigneeId()), ws.zone(), today);
            notifier.sendToGroup(ws.getId(), m);
            if (t.getAssigneeId() != null) {
                dm(t.getAssigneeId(), m, now);
            }
        }
        return overdue.size();
    }

    @Override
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
            TeamProgress p = team.progress(ws.getId());
            if (done.isEmpty() && p.open().isEmpty()) {
                continue;
            }
            if (notifier.sendToGroup(ws.getId(), TeamReplyBuilder.weekly(ws.getName(), done, p, team::nameOf))) {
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
