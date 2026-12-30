package vn.botnhacviec.focus.constants;

/**
 * Các ô nhớ ngữ cảnh của một tài khoản chat. Mỗi ô giữ một thứ đang nói dở và tự hết hạn.
 * Mã là số không dương để không trùng với mã nhóm chat (luôn dương) dùng chung bảng.
 */
public enum FocusSlot {
    /** Ghi chú hoặc lịch vừa hiện, để hiểu “sửa cái đó”. */
    SHOWN_ITEMS(0),
    /** Danh sách thu chi đang chờ duyệt. */
    EXPENSE_BATCH(-1),
    /** Một khoản đang chờ xác nhận sửa hoặc xóa. */
    EXPENSE_CONFIRMATION(-2),
    DEBT_CONTEXT(-3),
    FINANCE_CONTEXT(-4),
    RECEIVABLE_CONTEXT(-5),
    /** Bản nháp lịch hoặc ghi chú đang chờ “ừ”. */
    REMINDER_DRAFT(-6),
    /** Mục vừa làm gần nhất. */
    RECENT_ITEM(-20),
    /** Việc đang chờ người dùng cho biết giờ. */
    WAITING_FOR_TIME(-21),
    /** Nhiều khoản vừa ghi cùng lúc. */
    RECORDED_BATCH(-22),
    HEARD_PRICES(-23),
    BUYING_ITEM(-24),
    PROPOSED_REMINDER(-25),
    TALK_TOPIC(-26),
    CHOICES(-27),
    /** Lời nhắc bot vừa gửi. */
    FIRED_REMINDER(-28),
    /** Tính năng mới đang nói dở, xem FeatureContextService. */
    FEATURE(-30),
    /** Khoản nợ đang nói tới. Phiên thu chi bị xóa mỗi lần bot đọc thử một câu khác, nên giữ riêng ở đây. */
    DEBT_TALK(-31),
    /** Ảnh vừa gửi, để bấm “Đọc hóa đơn”. */
    LAST_PHOTO(-32);

    private final long key;

    FocusSlot(long key) {
        this.key = key;
    }

    public long key() {
        return key;
    }
}
