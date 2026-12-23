package vn.botnhacviec.timetable.constants;

public final class TimetableMessages {

    public static final String ADDED = "📚 Đã thêm vào thời khóa biểu:%s\nMình nhắc trước %s mỗi buổi.";
    public static final String SHIFT_ADDED = "🗓 Đã ghi lịch làm:%s\nMình nhắc trước %s mỗi ca.";
    public static final String CHANGED = "📚 Đã sửa:%s";
    public static final String LINE = "\n• %s · %s lúc %s%s%s";
    public static final String LINE_PLACE = " · %s";
    public static final String LINE_UNTIL = " · tới %s";
    public static final String LINE_EVERY = " · %d tuần một lần";
    public static final String LIMIT = "Thời khóa biểu tối đa %d buổi mỗi tuần. Bạn xóa bớt môn cũ giúp mình.";
    public static final String SAVED = "👌 Đã lưu rồi.";
    public static final String DROPPED = "Được, mình bỏ %s khỏi thời khóa biểu.";
    public static final String REMOVED = "Đã bỏ %s khỏi thời khóa biểu.";
    public static final String ASK_CLEAR = "Xóa hết thời khóa biểu, gồm %d buổi mỗi tuần? Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String CLEARED = "Đã xóa hết thời khóa biểu.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String ASK_UNTIL = "Kỳ này học tới ngày nào? Ví dụ “học tới hết 15/1”.";
    public static final String NOTHING = "Bạn chưa có thời khóa biểu. Ví dụ “thời khóa biểu: Toán 2-4-6 7h30 phòng A2; Lý thứ 3 9h”.";
    public static final String LIST = "📚 Thời khóa biểu%s";
    public static final String LIST_DAY = "\n\n%s";
    public static final String LIST_SLOT = "\n• %s · %s%s";
    public static final String DAY = "📚 %s:%s";
    public static final String DAY_NONE = "📚 %s không có buổi nào.";
    public static final String WEEK_NONE = "📚 Tuần đó không có buổi nào.";
    public static final String REMAINING = "📚 Tuần này còn %d buổi %s.%s";
    public static final String WHICH_DAYS = "📚 %s:%s";
    public static final String NEXT = "📚 Buổi %s gần nhất: %s%s.";
    public static final String NEXT_NONE = "📚 Hai tháng tới không thấy buổi %s nào.";
    public static final String PLACE = "📍 %s: %s.";
    public static final String PLACE_UNKNOWN = "Chưa ghi phòng của %s. Nhắn “phòng đổi sang A2” để ghi.";
    public static final String FREE = "🕐 %s rảnh các khoảng: %s.";
    public static final String FREE_NOTE = " Mình tính mỗi buổi khoảng %d tiếng.";
    public static final String FREE_ALL = "🕐 %s không có buổi nào, rảnh cả ngày.";
    public static final String FREE_RANGE = "%s–%s";
    public static final String SKIPPED = "Đã ghi nghỉ %s%s. Bot không nhắc các buổi này. Nhắn “thôi buổi đó vẫn học” để bỏ.";
    public static final String SKIPPED_RANGE = "từ %s tới %s";
    public static final String OF_SUBJECT = " môn %s";
    public static final String UNSKIPPED = "Đã bỏ ngày nghỉ vừa ghi, mình vẫn nhắc như cũ.";
    public static final String NOT_SKIPPED = "Mình chưa ghi ngày nghỉ nào nên vẫn nhắc như bình thường.";
    public static final String ONCE = "📚 Buổi %s %s, chỉ riêng lần này. Mình nhắc trước %s.";
    public static final String SHIFT_NONE = "🗓 %s bạn không có ca nào.";
    public static final String SHIFT_DAY = "🗓 %s:%s";
    public static final String SHIFT_ROTATE = "🗓 Đã đổi: lịch này lặp lại hai tuần một lần.";
    public static final String SHIFT_SWAPPED = "🗓 %s đổi sang %s%s, chỉ riêng ngày đó.";
    public static final String SHIFT_WITH = " (đổi với %s)";
    public static final String SHIFT_COVERED = "🗓 Đã ghi %s có người trực thay, mình không nhắc ca đó.";
    public static final String REMIND = "📚 %s bắt đầu lúc %s%s.";
    public static final String REMIND_SHIFT = "🗓 %s bắt đầu lúc %s%s.";
    public static final String NOTE = " · %s";
    public static final String ONLINE = "học online";
    public static final String AND_NAMES = ", ";
    public static final String WEEKLY = " hằng tuần";

    private TimetableMessages() {
    }
}
