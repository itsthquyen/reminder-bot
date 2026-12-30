package vn.botnhacviec.nag.constants;

/** Câu trả lời khi đặt lời nhắc lặp từ lúc làm xong và luân phiên. Chỗ %s được điền bằng formatted(). */
public final class ReminderCareMessages {

    public static final String AFTER_DONE = "✅ Đã đặt: %s\n⏰ Lần tới: %s\n🔁 Bấm ✔️ Xong lúc nào thì %s sau đó mình nhắc lại.";
    public static final String TURNS = "✅ Đã đặt luân phiên: %s\n⏰ Lần tới: %s\n👤 Theo lượt: %s\nBấm ✔️ Xong thì lượt sau tới người kế tiếp.";
    public static final String TURNS_NEED_TIME = "Mấy giờ thì nhắc? Ví dụ “luân phiên rửa bát: mẹ, Nam mỗi ngày 20h”.";
    public static final String TURNS_BAD_TIME = "Mình chưa đọc được giờ nhắc. Chưa đặt gì. Ví dụ “luân phiên rửa bát: mẹ, Nam mỗi ngày 20h”.";
    public static final String TURNS_PEOPLE = "Cần từ 2 đến 10 tên, mỗi tên tối đa 40 ký tự. Chưa đặt gì.";
    public static final String REMIND = "nhắc %s %s";
    public static final String ARROW = " → ";

    private ReminderCareMessages() {
    }
}
