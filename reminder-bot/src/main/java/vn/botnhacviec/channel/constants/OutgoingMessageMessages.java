package vn.botnhacviec.channel.constants;

/** Câu trả lời của OutgoingMessage. Chỗ %s được điền bằng formatted(). */
public final class OutgoingMessageMessages {

    // login
    public static final String MO_DASHBOARD_LINK_DUNG_1 = 
            "🖥️ Mở dashboard (link dùng 1 lần, hết hạn sau 10 phút):\n%s\n\nĐừng gửi link này cho người khác.";

    private OutgoingMessageMessages() {
    }

    // sendPhoto
    public static final String NO_PHOTO = "\n(nền tảng này chưa hỗ trợ gửi ảnh)";

    /** Gọi một người khi không biết tên. */
    public static final String UNKNOWN_NAME = "bạn";
}
