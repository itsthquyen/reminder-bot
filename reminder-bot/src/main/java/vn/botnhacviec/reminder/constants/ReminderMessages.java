package vn.botnhacviec.reminder.constants;

/** Câu trả lời của ReminderService. Chỗ %s được điền bằng formatted(). */
public final class ReminderMessages {

    // create
    public static final String PARSERESULT_CO_LOI = "ParseResult có lỗi: %s";

    // checkLimits
    public static final String GOI_MIEN_PHI_GIU_TOI = "Gói miễn phí giữ tối đa %s nhắc đang chờ.";
    public static final String GOI_MIEN_PHI_CO_TOI = "Gói miễn phí có tối đa %s nhắc lặp lại.";

    private ReminderMessages() {
    }
}
