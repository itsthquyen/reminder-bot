package vn.botnhacviec.expense.constants;

public final class FinancePolicyConstants {

    /** Giữ chỗ một câu trả lời đang gửi lại, để hai tiến trình không cùng gửi. */
    public static final long RETRY_LEASE_SECONDS = 2 * 60;

    public static final String PAUSED="Sổ tài chính đang ở chế độ chỉ đọc. Chưa ghi thay đổi.";

    private FinancePolicyConstants() {
    }
}
