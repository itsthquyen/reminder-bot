package vn.botnhacviec.feature.constants;

/** Các loại tin bot tự gửi mà người dùng bật tắt được. Tên nằm trong dữ liệu đã lưu nên không đổi. */
public enum NoticeTopic {
    NEWS("Tin nóng", true),
    WEEKLY("Tổng kết tuần", true),
    MONTHLY("Tổng kết tháng", true),
    EVENING("Nhắc ghi chi tiêu", true),
    /** Tự ghi vào sổ là chuyện khác với gửi tin, nên “bật tự động” không tự mở. */
    BANK("Tự ghi từ ngân hàng", false);

    private final String shown;
    private final boolean withAll;

    NoticeTopic(String shown, boolean withAll) {
        this.shown = shown;
        this.withAll = withAll;
    }

    public String shown() {
        return shown;
    }

    /** Câu “bật tự động” có mở loại này không. */
    public boolean withAll() {
        return withAll;
    }
}
