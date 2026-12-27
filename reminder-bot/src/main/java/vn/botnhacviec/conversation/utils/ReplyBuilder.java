package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ReplyBuilderMessages;
import vn.botnhacviec.conversation.constants.ReplyBuilderPatterns;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Toàn bộ câu chữ bot nói. Gom một chỗ để dễ sửa giọng văn. */
public final class ReplyBuilder {

    private ReplyBuilder() {
    }


    public static OutgoingMessage welcome(String name) {
        String hi = name == null || name.isBlank() ? ReplyBuilderMessages.CHAO_BAN : ReplyBuilderMessages.CHAO.formatted(name);
        return new OutgoingMessage(ReplyBuilderMessages.WELCOME_TEXT.formatted(hi, ReplyBuilderPatterns.HELP), MENU);
    }

    public static OutgoingMessage help() {
        return new OutgoingMessage(ReplyBuilderPatterns.HELP, MENU);
    }

    /** Nút menu: khóa sau "menu:" → câu lệnh chạy hộ người dùng khi bấm. */
    public static final java.util.Map<String, String> MENU_COMMANDS = java.util.Map.of(
            "list", "/list", "notes", "/ghichu", "today", ReplyBuilderMessages.TONG_CHI_HOM_NAY, "month", ReplyBuilderMessages.THU_CHI_THANG_NAY,
            "debts", ReplyBuilderMessages.SO_NO, "settings", "/caidat", "web", "/dangnhap", "help", "/help", "plan", "/plan");

    /** Câu mẫu để người mới làm thử bằng một lần bấm: khóa sau "try:" → câu chạy như tự gõ. */
    private static final java.util.Map<String, String> TRY_OUT = java.util.Map.of(
            "soon", ReplyBuilderMessages.TRY_SOON_TEXT, "tomorrow", ReplyBuilderMessages.TRY_TOMORROW_TEXT);

    /** Câu lệnh chạy hộ khi bấm nút menu hoặc nút làm thử, null nếu là nút khác. */
    public static String tapped(String data) {
        if (data.startsWith("menu:")) return MENU_COMMANDS.get(data.substring(5));
        return data.startsWith("try:") ? TRY_OUT.get(data.substring(4)) : null;
    }

    public static OutgoingMessage start(String name) {
        String hi = name == null || name.isBlank() ? ReplyBuilderMessages.CHAO_BAN : ReplyBuilderMessages.CHAO.formatted(name);
        return new OutgoingMessage(ReplyBuilderMessages.START_TEXT.formatted(hi), MENU);
    }

    public static OutgoingMessage tryOut() {
        return new OutgoingMessage(ReplyBuilderMessages.TRY_OUT, List.of(
                List.of(new Button(ReplyBuilderMessages.TRY_SOON, "try:soon")),
                List.of(new Button(ReplyBuilderMessages.TRY_TOMORROW, "try:tomorrow"))));
    }

    private static final List<List<Button>> MENU = List.of(
            List.of(new Button(ReplyBuilderMessages.KE_HOACH, "menu:plan")),
            List.of(new Button(ReplyBuilderMessages.VIEC_SAP_TOI, "menu:list"), new Button(ReplyBuilderMessages.GHI_CHU, "menu:notes")),
            List.of(new Button(ReplyBuilderMessages.CHI_HOM_NAY, "menu:today"), new Button(ReplyBuilderMessages.THU_CHI_THANG_NAY_2, "menu:month")),
            List.of(new Button(ReplyBuilderMessages.SO_NO_2, "menu:debts"), new Button(ReplyBuilderMessages.CAI_DAT, "menu:settings")),
            List.of(new Button(ReplyBuilderMessages.MO_WEB, "menu:web"), new Button(ReplyBuilderMessages.HUONG_DAN, "menu:help")));

    public static OutgoingMessage menu() {
        return new OutgoingMessage(ReplyBuilderMessages.BAM_DE_CHON_NHANH, MENU);
    }

    /** Câu lệnh ứng với chữ trên nút menu (bàn phím ghim gửi lại đúng chữ đó), hoặc null. */
    public static String menuCommand(String label) {
        return MENU.stream().flatMap(List::stream).filter(b -> b.label().equals(label))
                .map(b -> MENU_COMMANDS.get(b.data().substring(5))).findFirst().orElse(null);
    }

    public static OutgoingMessage noTime() {
        return OutgoingMessage.of(ReplyBuilderMessages.MINH_CHUA_THAY_THOI_GIAN);
    }

    public static OutgoingMessage invalidTime() {
        return OutgoingMessage.of(ReplyBuilderMessages.CHUA_DAT_LICH_KIEM_TRA);
    }

    public static OutgoingMessage past() {
        return OutgoingMessage.of(ReplyBuilderMessages.THOI_DIEM_NAY_DA_QUA);
    }

    public static OutgoingMessage limit(String reason) {
        return OutgoingMessage.of(ReplyBuilderMessages.XOA_BOT_NHAC_CU_BANG.formatted(reason));
    }

    public static OutgoingMessage created(Reminder r, int index, boolean timeDefaulted, boolean fireAdjusted,
                                          ZoneId zone, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append(ReplyBuilderMessages.DA_DAT_NHAC).append(r.getContent()).append('\n');
        sb.append("⏰ ").append(VnFormat.when(local(r.getEventAt(), zone), today));
        Recurrence rec = r.recurrenceRule();
        if (rec != null) {
            sb.append(ReplyBuilderMessages.LAP_LAI).append(rec.describe());
        }
        if (r.getRemindBeforeMinutes() != null) {
            sb.append(ReplyBuilderMessages.NHAC_TRUOC).append(VnFormat.duration(r.getRemindBeforeMinutes()))
                    .append(" → ").append(VnFormat.when(local(r.getFireAt(), zone), today));
            if (fireAdjusted) {
                sb.append(ReplyBuilderMessages.SAT_GIO_ROI_NEN_MINH);
            }
        }
        if (timeDefaulted) {
            sb.append(ReplyBuilderMessages.BAN_CHUA_NOI_GIO_NEN)
                    .append(VnFormat.time(local(r.getEventAt(), zone).toLocalTime()))
                    .append(ReplyBuilderMessages.DOI_GIO_SUA).append(index).append(" 9h");
        }
        return ItemActions.reminder(sb.toString(), r.getId());
    }

    public static List<OutgoingMessage> list(List<Reminder> items, ZoneId zone, LocalDate today, int offset) {
        if (items.isEmpty() || offset >= items.size()) {
            return List.of(OutgoingMessage.of(items.isEmpty() ? ReplyBuilderMessages.BAN_CHUA_CO_VIEC_NAO : ReplyBuilderMessages.HET_DANH_SACH_XEM_LAI));
        }
        List<OutgoingMessage> result = new java.util.ArrayList<>();
        int end = Math.min(items.size(), offset + ItemActions.PAGE);
        for (int i = offset; i < end; i++) {
            Reminder r = items.get(i);
            String header = i == offset ? ReplyBuilderMessages.VIEC_SAP_TOI_2.formatted(items.size()) : "";
            var message = ItemActions.reminder(header + (i + 1) + ". " + (r.isRecurring() ? ReplyBuilderMessages.LIST_TEXT : "")
                    + VnFormat.when(local(r.getEventAt(), zone), today) + " — " + r.getContent(), r.getId());
            result.add(i + 1 == end && end < items.size() ? ItemActions.more(message, "reminder", end) : message);
        }
        return result;
    }

    public static OutgoingMessage due(Reminder r, ZoneId zone, LocalDate today, Instant nextOccurrence) {
        StringBuilder sb = new StringBuilder(ReplyBuilderMessages.DEN_GIO).append(r.getContent());
        sb.append(ReplyBuilderMessages.DUE_TEXT).append(VnFormat.when(local(r.getEventAt(), zone), today));
        if (r.getRemindBeforeMinutes() != null) {
            sb.append(ReplyBuilderMessages.CON).append(VnFormat.duration(r.getRemindBeforeMinutes())).append(ReplyBuilderMessages.NUA_LA_DEN_GIO);
        }
        if (nextOccurrence != null) {
            sb.append(ReplyBuilderMessages.LAN_TOI).append(VnFormat.when(local(nextOccurrence, zone), today));
        }
        return new OutgoingMessage(sb.toString(), dueButtons(r.getId()));
    }

    /** Hàng nút dưới lời nhắc: Xong, hoãn 10 phút, 1 giờ, mai. */
    public static List<List<Button>> dueButtons(long id) {
        return List.of(
                List.of(new Button(ReplyBuilderMessages.XONG, CallbackData.encode(Action.DONE, id)),
                        new Button(ReplyBuilderMessages.DUE_TEXT_10_PHUT, CallbackData.encode(Action.SNOOZE_10, id))),
                List.of(new Button(ReplyBuilderMessages.DUE_TEXT_1_GIO, CallbackData.encode(Action.SNOOZE_60, id)),
                        new Button(ReplyBuilderMessages.MAI, CallbackData.encode(Action.TOMORROW, id))));
    }

    public static OutgoingMessage digest(List<Reminder> items, ZoneId zone, LocalDate today) {
        if (items.isEmpty()) return OutgoingMessage.of(ReplyBuilderMessages.CHAO_BUOI_SANG_HOM_NAY + VnFormat.dayName(today.getDayOfWeek()) + ReplyBuilderMessages.CHUA_CO_VIEC_NAO);
        StringBuilder sb = new StringBuilder(ReplyBuilderMessages.CHAO_BUOI_SANG_HOM_NAY)
                .append(VnFormat.dayName(today.getDayOfWeek())).append(ReplyBuilderMessages.BAN_CO).append(items.size())
                .append(ReplyBuilderMessages.VIEC);
        for (Reminder r : items) {
            sb.append("\n• ").append(VnFormat.time(local(r.getEventAt(), zone).toLocalTime()))
                    .append(" — ").append(r.getContent());
        }
        sb.append(ReplyBuilderMessages.XEM_TAT_CA_LIST);
        return OutgoingMessage.of(sb.toString());
    }

    public static OutgoingMessage settings(AppUser u, Workspace ws, Instant now) {
        String digest = u.getDigestTime() == null ? ReplyBuilderMessages.TAT_BAT_TOMTAT_07_00
                : ReplyBuilderMessages.DOI_TOMTAT_06_30_TAT.formatted(VnFormat.time(u.getDigestTime()));
        if (u.getBriefingMorning() != null)
            digest = ReplyBuilderMessages.BAN_TIN_CA_NHAN_VA.formatted(u.getBriefingMorning(), u.getBriefingEvening());
        String quiet = u.getQuietFrom() == null ? ReplyBuilderMessages.TAT_BAT_YENLANG_23_00
                : ReplyBuilderMessages.TAT_YENLANG.formatted(VnFormat.time(u.getQuietFrom()), VnFormat.time(u.getQuietTo()));
        String plan = switch (ws.effectivePlan(now)) {
            case FREE -> ReplyBuilderMessages.MIEN_PHI;
            case PRO -> "Pro";
            default -> ws.effectivePlan(now).name();
        };
        return OutgoingMessage.of(ReplyBuilderMessages.CAI_DAT_CUA_BAN_MUI.formatted(u.getTimezone(), digest, quiet, plan));
    }

    public static OutgoingMessage groupNotSupported() {
        return OutgoingMessage.of(ReplyBuilderMessages.CHE_DO_NHOM_SE_CO);
    }

    public static OutgoingMessage text(String s) {
        return OutgoingMessage.of(s);
    }

    private static LocalDateTime local(Instant i, ZoneId zone) {
        return LocalDateTime.ofInstant(i, zone);
    }
}
