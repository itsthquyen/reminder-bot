package vn.botnhacviec.insight.constants;

/** Câu chữ của việc nhắc ghi thu chi cuối ngày. Chỗ %s được điền bằng formatted(). */
public final class MoneyHabitMessages {

    public static final String INVITE = "Bạn ghi sổ đều quá 👏 Mình giúp thêm hai việc này nhé?\n"
            + "🔔 21:00, nếu hôm đó bạn chưa ghi gì thì mình nhắc\n📊 20:00 Chủ nhật, mình gửi tổng kết tiền của tuần\n"
            + "Mình chỉ hỏi một lần thôi.";
    public static final String BOTH_BUTTON = "Bật cả hai";
    public static final String EVENING_BUTTON = "🔔 Chỉ nhắc";
    public static final String WEEKLY_BUTTON = "📊 Chỉ tổng kết";
    public static final String NO_BUTTON = "Không cần";
    public static final String DECLINED = "Được, mình không hỏi lại. Muốn bật thì nhắn “nhắc ghi chi tiêu” hoặc “bật tổng kết tuần”.";

    public static final String EVENING_ON = "🔔 %s mỗi ngày, nếu hôm đó bạn chưa ghi khoản nào thì mình nhắc. Đã ghi rồi thì mình im. "
            + "Tắt bằng “tắt nhắc ghi chi tiêu”.";
    public static final String EVENING_OFF = "Đã tắt nhắc ghi chi tiêu.";
    public static final String EVENING_REMINDER = "📝 Hôm nay bạn chưa ghi khoản nào. Có chi gì thì nhắn luôn nhé, ví dụ “ăn trưa 45k, gửi xe 5k”.";
    public static final String EVENING_LAST = "\n\nMấy hôm nay bạn không ghi nên từ mai mình thôi nhắc. Muốn nhắc lại thì nhắn “nhắc ghi chi tiêu”.";
    public static final String NOTHING_BUTTON = "Hôm nay không chi";
    public static final String STOP_BUTTON = "Tắt nhắc";
    public static final String NOTHING_NOTED = "Ghi nhận, hôm nay không chi gì 👍";

    public static final String COMPARE_BUTTON = "So tháng trước";
    public static final String LARGEST_BUTTON = "Khoản lớn nhất";

    private MoneyHabitMessages() {
    }
}
