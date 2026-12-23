package vn.botnhacviec.journal.constants;

public final class JournalMessages {

    public static final String ON = "📔 Được. Mỗi tối %s mình hỏi một câu, bạn trả lời là mình ghi vào nhật ký. Không muốn viết thì nhắn “bỏ qua”.";
    public static final String WEEKEND = "📔 Được, mình chỉ hỏi vào thứ Bảy và Chủ nhật, lúc %s.";
    public static final String OFF = "📔 Đã tắt câu hỏi buổi tối. Các trang đã viết vẫn còn.";
    public static final String ASK = "📔 %s";
    public static final String GAVE_UP = "📔 Mình thấy bạn bận nên tạm thôi hỏi. Khi nào muốn viết lại, nhắn “bật nhật ký %s”.";
    public static final String ADDED = "📔 Đã ghi nhật ký %s.%s";
    public static final String APPENDED = "📔 Đã viết thêm vào %s.";
    public static final String MOOD_ONLY = "📔 Đã ghi tâm trạng %s: %d/10.";
    public static final String MOOD = " Tâm trạng %d/10.";
    public static final String SKIPPED = "Được, hôm nay nghỉ. Ngủ ngon nhé.";
    public static final String EDITED = "📔 Đã sửa trang %s.";
    public static final String UNDONE = "📔 Đã bỏ câu vừa viết.";
    public static final String MOVED = "📔 Đã chuyển sang trang %s.";
    public static final String ASK_DELETE = "Xóa trang nhật ký %s? Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String DELETED = "Đã xóa trang nhật ký %s.";
    public static final String ASK_CLEAR = "Xóa toàn bộ %d trang nhật ký? Không lấy lại được. Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String CLEARED = "Đã xóa hết nhật ký.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String LOCK = "Nhật ký được mã hóa trong máy chủ. Muốn người cầm máy không đọc được, bật mã PIN bằng /pin rồi khóa chat bằng /khoa.";
    public static final String PRIVACY = "Chỉ bạn xem được trong chat này và trên trang web khi đã đăng nhập. Nội dung được mã hóa trước khi lưu, bot không gửi cho ai và không dùng để hỏi AI.";
    public static final String PHOTO = "Trang nhật ký chưa kèm ảnh được. Bạn gửi ảnh kèm chú thích có ngày, mình lưu ở phần ghi chú.";
    public static final String ASK_TIME = "Bạn muốn mình hỏi lúc mấy giờ? Ví dụ “từ mai hỏi lúc 22h”.";
    public static final String SHOW = "📔 %s%s\n%s";
    public static final String SHOW_NONE = "📔 %s bạn chưa viết gì.";
    public static final String LIST = "📔 %s, %d trang:%s";
    public static final String LIST_LINE = "\n• %s: %s";
    public static final String LIST_NONE = "📔 %s chưa có trang nào.";
    public static final String FOUND = "📔 %d trang có nhắc tới “%s”:%s";
    public static final String FOUND_NONE = "📔 Không trang nào nhắc tới “%s”.";
    public static final String COUNT = "📔 Bạn đã viết %d ngày, trong đó tháng này %d ngày.";
    public static final String MOOD_REPORT = "📔 Tuần này tâm trạng trung bình %s/10 trong %d ngày có chấm điểm: %d ngày vui, %d ngày kém vui.";
    public static final String MOOD_NONE = "📔 Tuần này chưa có trang nào ghi tâm trạng. Lúc trả lời, bạn thêm “7 điểm” hoặc “buồn” là được.";
    public static final String EXPORT = "📔 Nhật ký của bạn, %d trang gần nhất:%s\n\nToàn bộ có trong tệp dữ liệu cá nhân, tải ở Cài đặt trên web.";
    public static final String THIS_MONTH = "Tháng này";
    public static final String NOTE_COMMAND = "ghi: %s";

    private JournalMessages() {
    }
}
