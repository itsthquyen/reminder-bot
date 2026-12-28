package vn.botnhacviec.keeping.constants;

public final class KeepingMessages {

    public static final String SAVED = "📍 Đã lưu ghi chú: %s ở %s. Sau này hỏi “%s ở đâu” là được.";
    public static final String MOVED = "📍 Đã đổi: %s giờ ở %s. Chỗ cũ: %s.";
    public static final String SAME = "📍 %s vẫn ở %s.";
    public static final String WHERE = "📍 %s ở %s%s%s.";
    public static final String DETAIL = " (%s)";
    public static final String HELD = ". Đang cho %s mượn";
    public static final String LENT = "📍 Đã ghi: %s đang cho %s mượn.";
    public static final String RETURNED = "📍 Đã ghi: %s đã được trả lại, chỗ để là %s.";
    public static final String IN_PLACE = "📍 Ở %s có: %s.";
    public static final String IN_PLACE_NONE = "Mình chưa thấy bạn ghi đồ nào ở %s.";
    public static final String ALL = "📍 Đồ đã cất:%s";
    public static final String ALL_LINE = "\n• %s · %s%s";
    public static final String ALL_NONE = "Bạn chưa ghi chỗ để đồ nào. Ví dụ “hộ chiếu để ở ngăn kéo thứ hai”.";
    public static final String HISTORY = "📍 %s từng để ở: %s. Giờ ở %s.";
    public static final String HISTORY_NONE = "📍 %s từ trước tới giờ chỉ ở %s.";
    public static final String DETAIL_SET = "📍 Đã ghi thêm: %s, %s.";
    public static final String ASK_REMOVE = "Quên chỗ để của %s luôn? Ghi chú tương ứng cũng bị xóa. Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String REMOVED = "Đã xóa chỗ để của %s.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String LOCK = "Mình chưa khóa riêng từng món được. Muốn không ai cầm máy đọc được, bật khóa cả chat bằng mã PIN: nhắn /khoa. Dữ liệu trong máy chủ đã được mã hóa.";
    public static final String LOST = "Tiếc quá. Bạn tìm thử các chỗ cũ: %s. Muốn xóa món này khỏi danh sách thì nhắn “xóa đi”.";
    public static final String NOT_FOUND = "Mình chỉ nhớ theo lời bạn ghi: %s. Trước đó: %s. Thấy ở chỗ khác thì nhắn “thấy rồi, ở …” để mình sửa.";
    public static final String NOTHING_BEFORE = "không có chỗ nào khác";
    public static final String NOTE_TEXT = "%s để ở %s";
    public static final String AND = ", ";

    public static final String WHICH_ITEM = "Món nào để ở %s vậy bạn? Nhắn kèm tên món giúp mình, ví dụ “chìa khóa để ở tủ giày”. Mình chưa lưu.";

    private KeepingMessages() {
    }
}
