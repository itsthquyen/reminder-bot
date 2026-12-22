package vn.botnhacviec.team.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.service.TeamService;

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
        String dm = botUsername == null || botUsername.isBlank() ? "mình" : "@" + botUsername;
        return """
                👥 Chế độ nhóm — giao việc và theo dõi tiến độ:
                • /giao @Nam làm slide thứ 5 20h – giao việc có hạn
                • /giao viết báo cáo mai 9h – tự nhận việc
                • /doi_han mai 15h – dời hạn việc bạn vừa giao trong 15 phút
                • /tiendo – xem tiến độ nhóm
                • /xong 12 – đánh dấu xong việc #12
                • /huyviec 12 – hủy việc #12 (người giao / trưởng nhóm)
                • /web – link xem tiến độ trên trình duyệt
                Gọi tên mình rồi nói thường cũng được, ví dụ “bot ơi slide xong chưa?”

                Người được giao sẽ được nhắc trước hạn 1 ngày và 2 giờ.
                📩 Mỗi người nên nhắn /start riêng với %s để nhận nhắc riêng; chưa nhắn thì mình nhắc trong nhóm."""
                .formatted(dm);
    }

    public static OutgoingMessage assigned(Task t, String assigneeName, boolean canDm, int reminders,
                                           String botUsername, ZoneId zone, LocalDate today) {
        StringBuilder sb = new StringBuilder("📌 Đã giao #").append(t.getId()).append(" cho ").append(assigneeName)
                .append(": ").append(t.getTitle());
        if (t.getDeadline() != null) {
            sb.append("\n⏰ Hạn: ").append(when(t.getDeadline(), zone, today));
            if (reminders > 0) {
                sb.append("\n🔔 Sẽ nhắc ").append(assigneeName).append(reminders == 2 ? " trước 1 ngày và 2 giờ" : " trước hạn");
            }
        } else {
            sb.append("\n(không có hạn)");
        }
        if (!canDm) {
            sb.append("\n⚠️ ").append(assigneeName).append(" chưa nhắn riêng với ")
                    .append(botUsername == null || botUsername.isBlank() ? "bot" : "@" + botUsername)
                    .append(" nên mình sẽ nhắc trong nhóm. Nhắn /start riêng với mình để nhận nhắc riêng nhé!");
        }
        return new OutgoingMessage(sb.toString(),
                List.of(List.of(new Button("✔️ Xong", "td:" + t.getId()))));
    }

    public static OutgoingMessage progress(TeamService.Progress p, Function<Long, String> names, ZoneId zone,
                                           LocalDate today) {
        List<Task> open = p.open();
        StringBuilder sb = new StringBuilder("📊 Tiến độ nhóm ").append(p.workspace().getName()).append('\n')
                .append("✅ ").append(p.recentlyDone().size()).append(" xong (7 ngày) · ⏳ ")
                .append(open.size() - p.overdue()).append(" đang làm · 🔴 ").append(p.overdue()).append(" trễ hạn\n");
        if (open.isEmpty() && p.recentlyDone().isEmpty()) {
            return OutgoingMessage.of(sb.append("\nChưa có việc nào. Giao việc: /giao @ten việc thứ 5 20h").toString());
        }
        for (Task t : open) {
            sb.append('\n').append(t.isOverdue(p.now()) ? "🔴 #" : "⏳ #").append(t.getId()).append(' ')
                    .append(t.getTitle()).append(" — ").append(names.apply(t.getAssigneeId()));
            if (t.getDeadline() != null) {
                sb.append(" — hạn ").append(when(t.getDeadline(), zone, today));
            }
        }
        int shown = 0;
        for (Task t : p.recentlyDone()) {
            if (shown++ == 5) {
                break;
            }
            sb.append("\n✅ #").append(t.getId()).append(' ').append(t.getTitle()).append(" — ")
                    .append(names.apply(t.getAssigneeId()));
        }
        sb.append("\n\nXong việc nào thì gõ /xong <số>, vd /xong ")
                .append(open.isEmpty() ? "12" : open.getFirst().getId());
        return OutgoingMessage.of(sb.toString());
    }

    public static OutgoingMessage myTasks(List<TeamService.MyTask> list, ZoneId zone, LocalDate today, Instant now) {
        if (list.isEmpty()) {
            return OutgoingMessage.of("🎉 Bạn không có việc nhóm nào đang chờ.");
        }
        StringBuilder sb = new StringBuilder("🗂️ Việc nhóm của bạn (" + list.size() + "):\n");
        for (TeamService.MyTask m : list) {
            Task t = m.task();
            sb.append('\n').append(t.isOverdue(now) ? "🔴 #" : "⏳ #").append(t.getId()).append(' ')
                    .append(t.getTitle()).append(" [").append(m.workspaceName()).append(']');
            if (t.getDeadline() != null) {
                sb.append(" — hạn ").append(when(t.getDeadline(), zone, today));
            }
        }
        sb.append("\n\nXong việc nào thì gõ /xong <số>");
        return OutgoingMessage.of(sb.toString());
    }

    public static OutgoingMessage done(Task t, String who) {
        return OutgoingMessage.of("✅ " + who + " đã xong #" + t.getId() + ": " + t.getTitle());
    }

    public static OutgoingMessage overdue(Task t, String assignee, ZoneId zone, LocalDate today) {
        return new OutgoingMessage("🔴 Việc #" + t.getId() + " \"" + t.getTitle() + "\" của " + assignee
                + " đã quá hạn (" + when(t.getDeadline(), zone, today) + ").",
                List.of(List.of(new Button("✔️ Đã xong rồi", "td:" + t.getId()))));
    }

    public static OutgoingMessage weekly(String groupName, List<Task> doneThisWeek, TeamService.Progress p,
                                         Function<Long, String> names) {
        StringBuilder sb = new StringBuilder("📅 Tổng kết tuần — nhóm ").append(groupName).append('\n')
                .append("✅ Đã xong: ").append(doneThisWeek.size()).append(" việc\n")
                .append("⏳ Còn lại: ").append(p.open().size()).append(" việc (🔴 ").append(p.overdue())
                .append(" trễ hạn)");
        Map<String, Integer> byPerson = new LinkedHashMap<>();
        for (Task t : doneThisWeek) {
            byPerson.merge(names.apply(t.getAssigneeId()), 1, Integer::sum);
        }
        if (!byPerson.isEmpty()) {
            sb.append("\n\n🏆 Đóng góp:");
            byPerson.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .forEach(e -> sb.append("\n• ").append(e.getKey()).append(": ").append(e.getValue()).append(" việc"));
        }
        sb.append("\n\nChúc cả nhóm tuần mới hiệu quả! 💪 Xem chi tiết: /tiendo");
        return OutgoingMessage.of(sb.toString());
    }

    public static String when(Instant i, ZoneId zone, LocalDate today) {
        return VnFormat.when(LocalDateTime.ofInstant(i, zone), today);
    }
}
