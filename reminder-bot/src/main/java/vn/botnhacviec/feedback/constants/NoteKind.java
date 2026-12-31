package vn.botnhacviec.feedback.constants;

/** Loại lời nhắn gửi tới chủ bot. Tên nằm trong dữ liệu đã lưu nên không đổi. */
public enum NoteKind {
    IDEA("góp ý", "💡"),
    BUG("báo lỗi", "🐞");

    private final String shown;
    private final String icon;

    NoteKind(String shown, String icon) {
        this.shown = shown;
        this.icon = icon;
    }

    public String shown() {
        return shown;
    }

    public String icon() {
        return icon;
    }
}
