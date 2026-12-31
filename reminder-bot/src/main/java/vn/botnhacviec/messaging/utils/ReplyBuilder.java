package vn.botnhacviec.messaging.utils;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.messaging.constants.ReplyBuilderMessages;
import vn.botnhacviec.messaging.constants.ReplyBuilderPatterns;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;

import java.time.Instant;
import java.util.List;

/** Toàn bộ câu chữ bot nói. Gom một chỗ để dễ sửa giọng văn. */
public final class ReplyBuilder {

    private ReplyBuilder() {
    }

    public static OutgoingMessage welcome(String name) {
        String hi = name == null || name.isBlank() ? ReplyBuilderMessages.CHAO_BAN : ReplyBuilderMessages.CHAO.formatted(name);
        return new OutgoingMessage(ReplyBuilderMessages.GREETING_THEN_BODY.formatted(hi, ReplyBuilderPatterns.HELP), MENU);
    }

    public static OutgoingMessage help() {
        return new OutgoingMessage(ReplyBuilderPatterns.HELP, MENU);
    }

    /** Nút trên bàn phím menu mà chữ đi sau chính là câu người dùng sẽ gửi. */
    public static final String SAY = "menu:say:";

    /** Nút menu: khóa sau "menu:" → câu lệnh chạy hộ người dùng khi bấm. */
    public static final java.util.Map<String, String> MENU_COMMANDS = java.util.Map.of(
            "list", "/list", "notes", "/ghichu", "today", ReplyBuilderMessages.TONG_CHI_HOM_NAY, "month", ReplyBuilderMessages.THU_CHI_THANG_NAY,
            "debts", ReplyBuilderMessages.SO_NO, "settings", "/caidat", "web", "/dangnhap", "help", "/help", "plan", "/plan");

    /** Câu mẫu để người mới làm thử bằng một lần bấm: khóa sau "try:" → câu chạy như tự gõ. */
    private static final java.util.Map<String, String> TRY_OUT = java.util.Map.of(
            "soon", ReplyBuilderMessages.TRY_SOON_SENTENCE, "tomorrow", ReplyBuilderMessages.TRY_TOMORROW_SENTENCE);

    /** Câu lệnh chạy hộ khi bấm nút menu hoặc nút làm thử, null nếu là nút khác. */
    public static String tapped(String data) {
        if (data.startsWith(SAY)) return data.substring(SAY.length());
        if (data.startsWith("menu:")) return MENU_COMMANDS.get(data.substring(5));
        return data.startsWith("try:") ? TRY_OUT.get(data.substring(4)) : null;
    }

    public static OutgoingMessage start(String name) {
        String hi = name == null || name.isBlank() ? ReplyBuilderMessages.CHAO_BAN : ReplyBuilderMessages.CHAO.formatted(name);
        return new OutgoingMessage(ReplyBuilderMessages.GREETING_WITH_EXAMPLES.formatted(hi), MENU);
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
        return menu(ReplyBuilderMessages.BAM_DE_CHON_NHANH);
    }

    /** Gửi lại bàn phím menu kèm một câu khác. */
    public static OutgoingMessage menu(String text) {
        return new OutgoingMessage(text, MENU);
    }

    /** Tin này mang theo bàn phím menu, không phải nút của riêng nó. */
    public static boolean carriesMenu(OutgoingMessage message) {
        return !message.buttons().isEmpty() && message.buttons().equals(MENU);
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

}
