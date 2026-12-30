package vn.botnhacviec.team.utils;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.team.constants.TeamReplyBuilderMessages;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.MyTask;
import vn.botnhacviec.team.dto.TeamProgress;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Câu chữ bot nói trong nhóm. */
public final class TeamReplyBuilder {

    private TeamReplyBuilder() {
    }

    public static String groupHelp(String botUsername) {
        String dm = botUsername == null || botUsername.isBlank() ? TeamReplyBuilderMessages.MINH : "@" + botUsername;
        return TeamReplyBuilderMessages.CHE_DO_NHOM_GIAO_VIEC
                .formatted(dm);
    }

    public static OutgoingMessage assigned(Task t, String assigneeName, boolean canDm, int reminders,
                                           String botUsername, ZoneId zone, LocalDate today) {
        StringBuilder sb = new StringBuilder(TeamReplyBuilderMessages.DA_GIAO).append(t.getId()).append(" cho ").append(assigneeName)
                .append(": ").append(t.getTitle());
        if (t.getDeadline() != null) {
            sb.append(TeamReplyBuilderMessages.HAN).append(when(t.getDeadline(), zone, today));
            if (reminders > 0) {
                sb.append(TeamReplyBuilderMessages.SE_NHAC).append(assigneeName)
                        .append(reminders == 2 ? TeamReplyBuilderMessages.TRUOC_1_NGAY_VA_2 : TeamReplyBuilderMessages.TRUOC_HAN);
            }
        } else {
            sb.append(TeamReplyBuilderMessages.KHONG_CO_HAN);
        }
        if (!canDm) {
            sb.append(TeamReplyBuilderMessages.WARNING_MARK).append(assigneeName).append(TeamReplyBuilderMessages.CHUA_NHAN_RIENG_VOI)
                    .append(botUsername == null || botUsername.isBlank() ? "bot" : "@" + botUsername)
                    .append(TeamReplyBuilderMessages.NEN_MINH_SE_NHAC_TRONG);
        }
        return new OutgoingMessage(sb.toString(),
                List.of(List.of(new Button(TeamReplyBuilderMessages.XONG, "td:" + t.getId()))));
    }

    public static OutgoingMessage progress(TeamProgress p, Function<Long, String> names, ZoneId zone,
                                           LocalDate today) {
        List<Task> open = p.open();
        StringBuilder sb = new StringBuilder(TeamReplyBuilderMessages.TIEN_DO_NHOM).append(p.workspace().getName()).append('\n')
                .append("✅ ").append(p.recentlyDone().size()).append(TeamReplyBuilderMessages.XONG_7_NGAY)
                .append(open.size() - p.overdue()).append(TeamReplyBuilderMessages.DANG_LAM).append(p.overdue()).append(TeamReplyBuilderMessages.TRE_HAN);
        if (open.isEmpty() && p.recentlyDone().isEmpty()) {
            return OutgoingMessage.of(sb.append(TeamReplyBuilderMessages.CHUA_CO_VIEC_NAO_GIAO).toString());
        }
        for (Task t : open) {
            sb.append('\n').append(t.isOverdue(p.now()) ? TeamReplyBuilderMessages.OPEN_TASK_MARK : "⏳ #").append(t.getId()).append(' ')
                    .append(t.getTitle()).append(" — ").append(names.apply(t.getAssigneeId()));
            if (t.getDeadline() != null) {
                sb.append(TeamReplyBuilderMessages.HAN_2).append(when(t.getDeadline(), zone, today));
            }
        }
        int shown = 0;
        for (Task t : p.recentlyDone()) {
            if (shown++ == 5) {
                break;
            }
            sb.append(TeamReplyBuilderMessages.DONE_TASK_MARK).append(t.getId()).append(' ').append(t.getTitle()).append(" — ")
                    .append(names.apply(t.getAssigneeId()));
        }
        sb.append(TeamReplyBuilderMessages.XONG_VIEC_NAO_THI_GO)
                .append(open.isEmpty() ? "12" : open.getFirst().getId());
        return new OutgoingMessage(sb.toString(), List.of(List.of(new OutgoingMessage.Button(TeamReplyBuilderMessages.MY_TASKS, TeamService.MINE_BUTTON))));
    }

    public static OutgoingMessage myTasks(List<MyTask> list, ZoneId zone, LocalDate today, Instant now) {
        if (list.isEmpty()) {
            return OutgoingMessage.of(TeamReplyBuilderMessages.BAN_KHONG_CO_VIEC_NHOM);
        }
        StringBuilder sb = new StringBuilder(TeamReplyBuilderMessages.VIEC_NHOM_CUA_BAN.formatted(list.size()));
        for (MyTask m : list) {
            Task t = m.task();
            sb.append('\n').append(t.isOverdue(now) ? TeamReplyBuilderMessages.OPEN_TASK_MARK : "⏳ #").append(t.getId()).append(' ')
                    .append(t.getTitle()).append(" [").append(m.workspaceName()).append(']');
            if (t.getDeadline() != null) {
                sb.append(TeamReplyBuilderMessages.HAN_2).append(when(t.getDeadline(), zone, today));
            }
        }
        sb.append(TeamReplyBuilderMessages.XONG_VIEC_NAO_THI_GO_2);
        return OutgoingMessage.of(sb.toString());
    }

    public static OutgoingMessage done(Task t, String who) {
        return OutgoingMessage.of(TeamReplyBuilderMessages.DA_XONG.formatted(who, t.getId(), t.getTitle()));
    }

    public static OutgoingMessage overdue(Task t, String assignee, ZoneId zone, LocalDate today) {
        return new OutgoingMessage(TeamReplyBuilderMessages.VIEC_CUA_DA_QUA_HAN.formatted(t.getId(), t.getTitle(), assignee,
                when(t.getDeadline(), zone, today)),
                List.of(List.of(new Button(TeamReplyBuilderMessages.DA_XONG_ROI, "td:" + t.getId()))));
    }

    public static OutgoingMessage weekly(String groupName, List<Task> doneThisWeek, TeamProgress p,
                                         Function<Long, String> names) {
        StringBuilder sb = new StringBuilder(TeamReplyBuilderMessages.TONG_KET_TUAN_NHOM).append(groupName).append('\n')
                .append(TeamReplyBuilderMessages.DA_XONG_2).append(doneThisWeek.size()).append(TeamReplyBuilderMessages.VIEC)
                .append(TeamReplyBuilderMessages.CON_LAI).append(p.open().size()).append(TeamReplyBuilderMessages.VIEC_2).append(p.overdue())
                .append(TeamReplyBuilderMessages.TRE_HAN_2);
        Map<String, Integer> byPerson = new LinkedHashMap<>();
        for (Task t : doneThisWeek) {
            byPerson.merge(names.apply(t.getAssigneeId()), 1, Integer::sum);
        }
        if (!byPerson.isEmpty()) {
            sb.append(TeamReplyBuilderMessages.DONG_GOP);
            byPerson.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .forEach(e -> sb.append("\n• ").append(e.getKey()).append(": ").append(e.getValue()).append(TeamReplyBuilderMessages.VIEC_3));
        }
        sb.append(TeamReplyBuilderMessages.CHUC_CA_NHOM_TUAN_MOI);
        return OutgoingMessage.of(sb.toString());
    }

    public static String when(Instant i, ZoneId zone, LocalDate today) {
        return VnFormat.when(LocalDateTime.ofInstant(i, zone), today);
    }
}
