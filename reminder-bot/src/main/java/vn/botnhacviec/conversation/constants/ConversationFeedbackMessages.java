package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ConversationFeedbackService. Chỗ %s được điền bằng formatted(). */
public final class ConversationFeedbackMessages {

    // describe
    public static final String NHUNG_LAN_BOT_CAN_HOI = "Những lần bot cần hỏi lại · 7 ngày qua";
    public static final String CHUA_CO_TRUONG_HOP_NAO = "%s\nChưa có trường hợp nào được thống kê.";
    public static final String CHI_THONG_KE_SO_LAN = "%s\nChỉ thống kê số lần. Dùng /hoc để dạy cách nói riêng hoặc /chitieu để xem ví dụ.";

    private ConversationFeedbackMessages() {
    }
}
