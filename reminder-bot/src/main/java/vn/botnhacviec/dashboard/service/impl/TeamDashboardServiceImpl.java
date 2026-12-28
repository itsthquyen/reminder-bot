package vn.botnhacviec.dashboard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.dashboard.constants.DashboardMessages;
import vn.botnhacviec.dashboard.dto.GroupDetailDto;
import vn.botnhacviec.dashboard.dto.GroupMemberDto;
import vn.botnhacviec.dashboard.dto.GroupSummaryDto;
import vn.botnhacviec.dashboard.dto.TaskDto;
import vn.botnhacviec.dashboard.service.TeamDashboardService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.service.UserService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class TeamDashboardServiceImpl implements TeamDashboardService {

    private final UserService users;
    private final TeamService team;
    private final TeamNotificationService notifier;
    private final WorkspaceMemberRepository members;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final TelegramProperties telegram;

    public TeamDashboardServiceImpl(UserService users, TeamService team, TeamNotificationService notifier, WorkspaceMemberRepository members,
            VietnameseTimeParser parser, TimeProvider time, TelegramProperties telegram) {
        this.users = users;
        this.team = team;
        this.notifier = notifier;
        this.members = members;
        this.parser = parser;
        this.time = time;
        this.telegram = telegram;
    }

    @Override
    public List<GroupSummaryDto> groups(long uid) {
        List<GroupSummaryDto> out = new ArrayList<>();
        for (WorkspaceMember m : members.findByUserId(uid)) {
            Optional<Workspace> ws = team.workspace(m.getWorkspaceId()).filter(w -> w.getType() == Workspace.Type.GROUP);
            ws.ifPresent(w -> {
                TeamProgress p = team.progress(w.getId());
                out.add(new GroupSummaryDto(w.getId(), w.getName(), m.getRole().name(), p.open().size(), p.overdue(),
                        p.recentlyDone().size()));
            });
        }
        return out;
    }

    @Override
    public GroupDetailDto group(long uid, long groupId) {
        WorkspaceMember me = membership(uid, groupId);
        AppUser u = user(uid);
        TeamProgress p = team.progress(groupId);
        LocalDate today = today(u);
        List<TaskDto> tasks = new ArrayList<>();
        p.open().forEach(t -> tasks.add(task(t, p.workspace(), u.zone(), today, p.now())));
        p.recentlyDone().forEach(t -> tasks.add(task(t, p.workspace(), u.zone(), today, p.now())));
        List<GroupMemberDto> ms = members.findByWorkspaceId(groupId).stream()
                .map(m -> new GroupMemberDto(m.getUserId(), team.nameOf(m.getUserId()), m.getRole().name())).toList();
        return new GroupDetailDto(groupId, p.workspace().getName(), me.getRole().name(), ms, tasks);
    }

    @Override
    public TaskDto assign(long uid, long groupId, String text, Long assigneeId) {
        membership(uid, groupId);
        AppUser actor = user(uid);
        Long target = assigneeId == null ? uid : assigneeId;
        membership(target, groupId);
        AppUser assignee = user(target);
        Workspace ws = team.workspace(groupId).orElseThrow();
        ZoneId zone = ws.zone();
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_CHUA_GHI_NOI_DUNG);
        }
        ParseResult p = parser.parse(text.strip(), time.nowIn(zone));
        if (p.error() == ParseResult.Error.PAST) {
            throw ApiException.badRequest(DashboardMessages.THOI_HAN_NAY_DA_QUA);
        }
        String title = p.ok() ? p.content() : text.strip();
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_CHUA_GHI_NOI_DUNG);
        }
        title = Character.toUpperCase(title.charAt(0)) + title.substring(1);
        Instant deadline = p.ok() ? p.eventAt().atZone(zone).toInstant() : null;
        TaskAssignment a = team.assign(ws, actor, assignee, title, deadline);
        boolean canDm = users.accountsOf(target).stream().anyMatch(ChannelAccount::isDmOpen);
        notifier.sendToGroup(groupId, TeamReplyBuilder.assigned(a.task(), team.nameOf(target), canDm, a.reminders(),
                telegram.username(), zone, today(actor)));
        return task(a.task(), ws, actor.zone(), today(actor), time.now());
    }

    @Override
    public void changeTask(long uid, long taskId, boolean done) {
        AppUser u = user(uid);
        ChangeOutcome out = done ? team.complete(taskId, u, null) : team.cancel(taskId, u, null);
        switch (out) {
            case ChangeOutcome.Ok ok -> notifier.sendToGroup(ok.task().getWorkspaceId(), done
                    ? TeamReplyBuilder.done(ok.task(), team.nameOf(uid))
                    : OutgoingMessage.of(DashboardMessages.DA_HUY.formatted(team.nameOf(uid), taskId, ok.task().getTitle())));
            case ChangeOutcome.NotFound n -> throw ApiException.notFound(DashboardMessages.KHONG_TIM_THAY_VIEC_NAY);
            case ChangeOutcome.Forbidden f -> throw ApiException.forbidden(done
                    ? DashboardMessages.CHI_NGUOI_DUOC_GIAO_VIEC
                    : DashboardMessages.CHI_NGUOI_GIAO_VIEC_HOAC);
            case ChangeOutcome.AlreadyClosed c -> throw ApiException.badRequest(DashboardMessages.VIEC_NAY_DA_DONG_ROI);
        }
    }

    @Override
    public List<TaskDto> myTasks(long uid) {
        AppUser u = user(uid);
        LocalDate today = today(u);
        Instant now = time.now();
        return team.openTasksOf(uid).stream().map(m -> {
            Task t = m.task();
            return new TaskDto(t.getId(), t.getTitle(), t.getAssigneeId(), team.nameOf(t.getAssigneeId()),
                    t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), u.zone()), today),
                    t.getDeadline() == null ? null : LocalDateTime.ofInstant(t.getDeadline(), u.zone()).toString(),
                    t.isOverdue(now) ? "overdue" : "open", m.workspaceName(), t.getWorkspaceId());
        }).toList();
    }

    // ================================================================== tiện ích

    private WorkspaceMember membership(long uid, long groupId) {
        return members.findByWorkspaceIdAndUserId(groupId, uid)
                .orElseThrow(() -> ApiException.forbidden(DashboardMessages.BAN_KHONG_TRONG_NHOM_NAY));
    }

    private TaskDto task(Task t, Workspace ws, ZoneId zone, LocalDate today, Instant now) {
        String status = t.getStatus() == Task.Status.DONE ? "done" : t.isOverdue(now) ? "overdue" : "open";
        return new TaskDto(t.getId(), t.getTitle(), t.getAssigneeId(), team.nameOf(t.getAssigneeId()),
                t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), zone), today),
                t.getDeadline() == null ? null : LocalDateTime.ofInstant(t.getDeadline(), zone).toString(),
                status, ws.getName(), ws.getId());
    }

    private AppUser user(long uid) {
        return users.find(uid).orElseThrow(() -> new ApiException(HttpCodes.UNAUTHORIZED, DashboardMessages.TAI_KHOAN_KHONG_CON_TON));
    }

    private LocalDate today(AppUser u) {
        return time.nowIn(u.zone()).toLocalDate();
    }
}
