package vn.botnhacviec.common.constants;

/** Bot nhớ một việc đang nói dở trong bao lâu, tính bằng giây. */
public final class TalkTimeouts {

    /** Chờ người dùng xác nhận sửa, xóa hoặc lưu bản nháp. */
    public static final long CONFIRMATION_SECONDS = 5 * 60;
    /** Danh sách lựa chọn còn bấm được. */
    public static final long CHOICE_SECONDS = 10 * 60;
    /** Chủ đề đang nói: báo cáo, thời tiết, việc nhóm vừa giao. */
    public static final long CONTEXT_SECONDS = 15 * 60;
    /** Mục vừa làm, để hiểu “cái đó”. */
    public static final long RECENT_ITEM_SECONDS = 30 * 60;
    /** Lời nhắc vừa gửi, để hiểu “xong rồi”. */
    public static final long FIRED_REMINDER_SECONDS = 6 * 60 * 60;
    /** Khoản vừa bị nghi trùng, để hiểu “vẫn ghi”. */
    public static final long DUPLICATE_CHECK_SECONDS = 2 * 60;
    /** Giữ câu trả lời cũ để gửi lại khi nền tảng gửi trùng tin. */
    public static final long REPLAY_SECONDS = 7 * 24 * 60 * 60;

    private TalkTimeouts() {
    }
}
