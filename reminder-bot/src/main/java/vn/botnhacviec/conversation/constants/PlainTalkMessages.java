package vn.botnhacviec.conversation.constants;

/** Câu trả lời khi tin nhắn không phải là việc cần ghi: mã OTP, tin quảng cáo, điều kiện thời tiết. */
public final class PlainTalkMessages {

    public static final String ONE_TIME_CODE = "🔐 Đây là mã xác thực dùng một lần nên mình không lưu và không ghi gì. "
            + "Đừng gửi mã này cho ai, kể cả người tự xưng là nhân viên ngân hàng.";

    public static final String ADVERTISEMENT = "Tin này giống tin quảng cáo hoặc thông báo của nhà mạng nên mình không ghi gì. "
            + "Nếu bạn vừa chi tiền, nhắn riêng khoản đó, ví dụ “nạp điện thoại 50k”.";

    public static final String WEATHER_CONDITION = "Mình chưa xem thời tiết để tự nhắc được, nên chưa đặt lịch. "
            + "Muốn nhắc luôn dù trời thế nào, bạn nhắn việc kèm giờ, ví dụ “nhắc tôi mai 7h mang áo mưa”.";

    public static final String SAVED_MONEY = "Chưa ghi. Tiền để dành không phải khoản thu mới. "
            + "Muốn cộng vào mục tiêu tiết kiệm, bạn mở mục tiêu đó rồi nhắn “góp thêm” kèm số tiền.";

    private PlainTalkMessages() {
    }
}
