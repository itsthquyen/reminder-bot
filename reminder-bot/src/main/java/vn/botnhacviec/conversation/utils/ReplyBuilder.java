package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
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

    public static final String HELP = """
            🤖 Mình là bot nhắc việc. Cứ nhắn bình thường, ví dụ:
            • nhắc tôi mai 8h nộp bài
            • nhắc tôi chiều nay 3h họp nhóm
            • nhắc tôi thứ 6 tuần sau 14h30 thi
            • nhắc tôi 30 phút nữa gọi mẹ
            • nhắc tôi 20/12 8h thi, nhắc trước 1 ngày
            • nhắc tôi mỗi sáng 7h uống thuốc
            • nhắc tôi thứ 2, 4, 6 lúc 18h học tiếng Anh
            • nhắc tôi ngày 5 hàng tháng đóng tiền nhà
            • nhắc tôi sau 1 tiếng 15 phút lấy đồ
            • cứ 2 tiếng nhắc tôi đứng dậy
            • nhắc tôi từ thứ hai đến thứ sáu 8h chấm công
            • nhắc tôi 17h cuối mỗi tháng chốt sổ
            • nhắc tôi ngày 12/8 hằng năm sinh nhật mẹ

            🧠 Trợ lý cá nhân — lưu thông tin, hỏi lại bất cứ lúc nào:
            • xe mình để tầng B2 → hỏi “xe mình để đâu?”
            • sđt Lan là 0900000000 → hỏi “số điện thoại Lan là gì?”
            • lưu lại màu yêu thích của An là xanh
            • vừa lưu hoặc tìm thấy một ghi chú? Nhắn “sửa lại” hoặc “sửa lại thành …”
            • vừa đặt lịch? Nhắn “đổi sang 9h” để giữ ngày và đổi giờ
            • khi đang sửa, nhắn “hủy” để giữ nguyên
            • “xóa đi”, /xoa và /xoaghichu đều hỏi lại. Bấm 🗑️ Xác nhận xóa hoặc ❌ Hủy trong 5 phút.
            • nhắc tôi ngmai 8h nộp bt → hỏi “mai có việc gì?”
            • ăn trưa ngày 16/12 50k → hỏi “ăn trưa ngày 16/12 hết bao nhiêu?”
            • gửi ảnh (kèm chú thích càng tốt): hóa đơn, giấy tờ…
            • hỏi: pass wifi nhà Nam là gì? · gửi lại ảnh hóa đơn điện
            /ghichu – xem ghi chú · /tim wifi – tìm · /xoaghichu 5 – xóa

            Lệnh:
            /dangnhap hoặc /login – mở trang cá nhân để quản lý, xuất hoặc xóa dữ liệu
            /pin – bảo vệ tài khoản · /khoa – khóa ngay · /privacy – quyền riêng tư
            /id – xem mã tài khoản của bạn trên kênh này
            /chitieu – “ăn sáng 35k”, “mẹ cho 500k”, “thu chi tháng này” hoặc “bắt đầu chuyến Đà Lạt”
            /sotay – bộ nhớ, sinh nhật, dự án, hóa đơn, tiết kiệm và thói quen
            /hieusai – các lý do bot hỏi lại trong 7 ngày qua
            /hoc – dạy cách nói riêng, ví dụ “học: đi gym = nhắc tôi mỗi tối 7h tập gym”
            /thu – thử một câu · /dahoc – xem mẫu · /quen 12 – quên mẫu #12
            /list – xem việc sắp tới
            /xoa 2 – xóa việc số 2
            /sua 2 9h – đổi giờ việc số 2
            /caidat – xem cài đặt
            /tomtat 07:00 – giờ tóm tắt buổi sáng (/tomtat tat để tắt)
            /bantin 07:00 21:00 – lịch, hóa đơn, thói quen, sinh nhật; bản sáng kèm thời tiết và tin (/bantin tat để tắt)
            /thoitiet Đà Nẵng – xem thời tiết, chọn nơi · /tintuc – tin mới
            /taichinh – phân tích chi tiêu, dự báo và cảnh báo ngân sách
            Xếp lịch mai đọc sách · Tìm giờ trống mai
            Ảnh kèm /ocr hoặc /ocr thu, /ocr chi · Gửi thoại để xem trước lệnh
            /yenlang 23:00-06:00 – giờ không làm phiền (/yenlang tat để tắt)
            /cuatoi – việc nhóm được giao cho bạn · /xong 12 – xong việc #12
            /lienket – dùng chung với Zalo/Telegram
            /help – xem lại hướng dẫn này

            👥 Làm nhóm: thêm mình vào nhóm Telegram rồi gõ /help trong nhóm.""";

    public static OutgoingMessage welcome(String name) {
        String hi = name == null || name.isBlank() ? "Chào bạn!" : "Chào " + name + "!";
        return new OutgoingMessage(hi + " 👋\n\n" + HELP, MENU);
    }

    public static OutgoingMessage help() {
        return new OutgoingMessage(HELP, MENU);
    }

    /** Nút menu: khóa sau "menu:" → câu lệnh chạy hộ người dùng khi bấm. */
    public static final java.util.Map<String, String> MENU_COMMANDS = java.util.Map.of(
            "list", "/list", "notes", "/ghichu", "today", "tổng chi hôm nay", "month", "thu chi tháng này",
            "debts", "sổ nợ", "settings", "/caidat", "web", "/dangnhap", "help", "/help");

    private static final List<List<Button>> MENU = List.of(
            List.of(new Button("📋 Việc sắp tới", "menu:list"), new Button("🗂️ Ghi chú", "menu:notes")),
            List.of(new Button("💸 Chi hôm nay", "menu:today"), new Button("📊 Thu chi tháng này", "menu:month")),
            List.of(new Button("🧾 Sổ nợ", "menu:debts"), new Button("⚙️ Cài đặt", "menu:settings")),
            List.of(new Button("🌐 Mở web", "menu:web"), new Button("❓ Hướng dẫn", "menu:help")));

    public static OutgoingMessage menu() {
        return new OutgoingMessage("👇 Bấm để chọn nhanh:", MENU);
    }

    /** Câu lệnh ứng với chữ trên nút menu (bàn phím ghim gửi lại đúng chữ đó), hoặc null. */
    public static String menuCommand(String label) {
        return MENU.stream().flatMap(List::stream).filter(b -> b.label().equals(label))
                .map(b -> MENU_COMMANDS.get(b.data().substring(5))).findFirst().orElse(null);
    }

    public static OutgoingMessage noTime() {
        return OutgoingMessage.of("🤔 Mình chưa thấy thời gian trong câu này.\n"
                + "Bạn muốn đặt lịch, lưu hay tìm? Thử “nhắc tôi mai 8h nộp bài”, “lưu lại mã cửa 1234” hoặc “tìm mã cửa” nhé.\n"
                + "Bạn cũng có thể dạy mình bằng “học: câu bạn hay nói = câu mình hiểu” hoặc xem /hoc.");
    }

    public static OutgoingMessage invalidTime() {
        return OutgoingMessage.of("Chưa đặt lịch. Kiểm tra lại ngày, giờ và chu kỳ lặp. Ví dụ “nhắc tôi mỗi ngày 8h và 20h đọc sách”.");
    }

    public static OutgoingMessage past() {
        return OutgoingMessage.of("⌛ Thời điểm này đã qua rồi. Bạn kiểm tra lại ngày giờ nhé.");
    }

    public static OutgoingMessage limit(String reason) {
        return OutgoingMessage.of("🔒 " + reason + "\nXóa bớt nhắc cũ bằng /list và /xoa, hoặc nâng cấp gói Pro (sắp có).");
    }

    public static OutgoingMessage created(Reminder r, int index, boolean timeDefaulted, boolean fireAdjusted,
                                          ZoneId zone, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append("✅ Đã đặt nhắc: ").append(r.getContent()).append('\n');
        sb.append("⏰ ").append(VnFormat.when(local(r.getEventAt(), zone), today));
        Recurrence rec = r.recurrenceRule();
        if (rec != null) {
            sb.append("\n🔁 Lặp lại ").append(rec.describe());
        }
        if (r.getRemindBeforeMinutes() != null) {
            sb.append("\n🔔 Nhắc trước ").append(VnFormat.duration(r.getRemindBeforeMinutes()))
                    .append(" → ").append(VnFormat.when(local(r.getFireAt(), zone), today));
            if (fireAdjusted) {
                sb.append(" (sát giờ rồi nên mình nhắc ngay)");
            }
        }
        if (timeDefaulted) {
            sb.append("\nℹ️ Bạn chưa nói giờ nên mình chọn ")
                    .append(VnFormat.time(local(r.getEventAt(), zone).toLocalTime()))
                    .append(". Đổi giờ: /sua ").append(index).append(" 9h");
        }
        return ItemActions.reminder(sb.toString(), r.getId());
    }

    public static List<OutgoingMessage> list(List<Reminder> items, ZoneId zone, LocalDate today, int offset) {
        if (items.isEmpty() || offset >= items.size()) {
            return List.of(OutgoingMessage.of(items.isEmpty() ? "📭 Bạn chưa có việc nào sắp tới." : "Hết danh sách. Xem lại bằng /list."));
        }
        List<OutgoingMessage> result = new java.util.ArrayList<>();
        int end = Math.min(items.size(), offset + ItemActions.PAGE);
        for (int i = offset; i < end; i++) {
            Reminder r = items.get(i);
            String header = i == offset ? "📋 Việc sắp tới (" + items.size() + ")\n" : "";
            var message = ItemActions.reminder(header + (i + 1) + ". " + (r.isRecurring() ? "🔁 " : "")
                    + VnFormat.when(local(r.getEventAt(), zone), today) + " — " + r.getContent(), r.getId());
            result.add(i + 1 == end && end < items.size() ? ItemActions.more(message, "reminder", end) : message);
        }
        return result;
    }

    public static OutgoingMessage due(Reminder r, ZoneId zone, LocalDate today, Instant nextOccurrence) {
        StringBuilder sb = new StringBuilder("⏰ Đến giờ: ").append(r.getContent());
        sb.append("\n🕗 ").append(VnFormat.when(local(r.getEventAt(), zone), today));
        if (r.getRemindBeforeMinutes() != null) {
            sb.append("\n📌 Còn ").append(VnFormat.duration(r.getRemindBeforeMinutes())).append(" nữa là đến giờ");
        }
        if (nextOccurrence != null) {
            sb.append("\n🔁 Lần tới: ").append(VnFormat.when(local(nextOccurrence, zone), today));
        }
        long id = r.getId();
        return new OutgoingMessage(sb.toString(), List.of(
                List.of(new Button("✔️ Xong", CallbackData.encode(Action.DONE, id)),
                        new Button("⏰ +10 phút", CallbackData.encode(Action.SNOOZE_10, id))),
                List.of(new Button("⏰ +1 giờ", CallbackData.encode(Action.SNOOZE_60, id)),
                        new Button("📅 Mai", CallbackData.encode(Action.TOMORROW, id)))));
    }

    public static OutgoingMessage digest(List<Reminder> items, ZoneId zone, LocalDate today) {
        StringBuilder sb = new StringBuilder("☀️ Chào buổi sáng! Hôm nay ")
                .append(VnFormat.dayName(today.getDayOfWeek())).append(" bạn có ").append(items.size())
                .append(" việc:\n");
        for (Reminder r : items) {
            sb.append("\n• ").append(VnFormat.time(local(r.getEventAt(), zone).toLocalTime()))
                    .append(" — ").append(r.getContent());
        }
        sb.append("\n\nXem tất cả: /list");
        return OutgoingMessage.of(sb.toString());
    }

    public static OutgoingMessage settings(AppUser u, Workspace ws, Instant now) {
        String digest = u.getDigestTime() == null ? "tắt (bật: /tomtat 07:00)"
                : VnFormat.time(u.getDigestTime()) + " (đổi: /tomtat 06:30 · tắt: /tomtat tat)";
        if (u.getBriefingMorning() != null)
            digest = "bản tin cá nhân " + u.getBriefingMorning() + " và " + u.getBriefingEvening() + " (/bantin tat để tắt)";
        String quiet = u.getQuietFrom() == null ? "tắt (bật: /yenlang 23:00-06:00)"
                : VnFormat.time(u.getQuietFrom()) + "–" + VnFormat.time(u.getQuietTo()) + " (tắt: /yenlang tat)";
        String plan = switch (ws.effectivePlan(now)) {
            case FREE -> "Miễn phí";
            case PRO -> "Pro";
            default -> ws.effectivePlan(now).name();
        };
        return OutgoingMessage.of("⚙️ Cài đặt của bạn\n"
                + "• Múi giờ: " + u.getTimezone() + "\n"
                + "• Tóm tắt buổi sáng: " + digest + "\n"
                + "• Giờ yên lặng: " + quiet + "\n"
                + "• Gói: " + plan);
    }

    public static OutgoingMessage groupNotSupported() {
        return OutgoingMessage.of("👥 Chế độ nhóm sẽ có ở bản sau. Hiện tại bạn nhắn riêng cho mình nhé!");
    }

    public static OutgoingMessage text(String s) {
        return OutgoingMessage.of(s);
    }

    private static LocalDateTime local(Instant i, ZoneId zone) {
        return LocalDateTime.ofInstant(i, zone);
    }
}
