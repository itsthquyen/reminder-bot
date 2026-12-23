package vn.botnhacviec.medicine.constants;

public final class MedicineMessages {

    public static final String ADDED = "💊 Đã thêm %s\n%s\nCó thể nhắn thêm “mỗi lần 1 viên”, “còn 30 viên”, “uống sau ăn”.";
    public static final String CHANGED = "💊 %s\n%s";
    public static final String NAME_OF_PERSON = "%s của %s";
    public static final String LINE_TIMES = "⏰ %s hằng ngày";
    public static final String LINE_TIMES_EVERY = "⏰ %s, cách %d ngày một lần";
    public static final String LINE_DOSE = " · mỗi lần %s %s";
    public static final String LINE_NOTE = " · %s";
    public static final String LINE_STOCK = "\nCòn %s %s";
    public static final String LINE_DAYS_LEFT = ", đủ khoảng %d ngày";
    public static final String LINE_END = "\nUống tới hết ngày %s";
    public static final String LINE_UNTIL_EMPTY = "\nUống tới khi hết thuốc";
    public static final String REMINDER = "Uống %s (%s %s%s)";
    public static final String REMINDER_NOTE = ", %s";
    public static final String LIMIT = "Mình theo dõi tối đa %d loại thuốc. Bạn dừng bớt loại không dùng nữa nhé.";

    public static final String TAKEN = "✅ Đã ghi: uống %s lúc %s.";
    public static final String ALREADY_TAKEN = "Liều này đã được ghi là uống rồi.";
    public static final String SKIPPED = "Đã ghi: bỏ liều %s này.";
    public static final String MISSED = "Đã ghi: quên uống %s cữ %s. Bot không gợi ý uống bù; bạn xem tờ hướng dẫn hoặc hỏi dược sĩ nhé.";
    public static final String UNDONE = "Đã sửa lại: %s chưa uống.";
    public static final String NOTHING_TO_UNDO = "Chưa có liều nào vừa ghi là đã uống để sửa lại.";
    public static final String SNOOZED = "⏰ Được, %s nữa mình nhắc lại uống %s.";
    public static final String LOW_STOCK = "\n🟠 %s chỉ còn đủ khoảng %d ngày, bạn mua thêm nhé.";
    public static final String OUT_OF_STOCK = "\n🟠 Đã hết %s.";
    public static final String FINISHED = "💊 Đã hết đợt uống %s, mình thôi nhắc loại này.";

    public static final String ASK_DOCTOR = "Chuyện này bot không trả lời được vì có thể ảnh hưởng sức khỏe. Bạn hỏi bác sĩ hoặc dược sĩ giúp mình. Nếu khó thở, ngất hay phát ban nặng, hãy gọi 115.";
    public static final String ASK_COUNT = "Mua thêm bao nhiêu viên? Ví dụ “mua thêm 30 viên”.";
    public static final String ASK_STOCK_FIRST = "Bạn còn bao nhiêu %s? Ví dụ “còn 30 %s”. Biết số lượng thì mình mới dừng đúng lúc.";
    public static final String ASK_STOP = "Dừng nhắc uống %s luôn nhé? Nhắn “đồng ý” để dừng, “thôi” để giữ.";
    public static final String STOPPED = "Đã dừng nhắc uống %s. Lịch sử uống vẫn còn.";
    public static final String ASK_CLEAR = "Xóa toàn bộ lịch sử uống của mọi loại thuốc? Không lấy lại được. Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String CLEARED = "Đã xóa lịch sử uống thuốc. Lịch nhắc vẫn giữ nguyên.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String EVERY_ONE_TIME = " Lịch cách ngày chỉ nhắc được một giờ, mình lấy %s.";
    public static final String CANNOT_REMOVE = "%s chỉ có một giờ uống nên không bỏ bớt được. Muốn dừng hẳn, nhắn “dừng uống %s”.";
    public static final String NO_SUCH_TIME = "%s không có cữ %s. Đang uống lúc %s.";
    public static final String SAVED = "👌 Đã lưu rồi.";
    public static final String NAG_ON = "🔔 Được, tới giờ uống %s mình nhắc lại mỗi %s cho tới khi bạn báo đã uống.";

    public static final String NONE = "Bạn chưa khai báo thuốc nào. Ví dụ “thuốc huyết áp ngày 2 lần 8h và 20h, còn 30 viên”.";
    public static final String LIST = "💊 Thuốc đang uống";
    public static final String LIST_LINE = "\n\n%s\n%s";
    public static final String FOR_DOCTOR = "💊 Danh sách thuốc đang dùng, ngày %s";
    public static final String FOR_DOCTOR_END = "\n\nBạn có thể chuyển tiếp tin này cho bác sĩ.";
    public static final String STOCK = "💊 %s còn %s %s%s.";
    public static final String STOCK_UNKNOWN = "💊 %s: chưa biết còn bao nhiêu. Nhắn “còn 30 viên” để mình đếm giúp.";
    public static final String PART = "💊 %s uống:%s";
    public static final String PART_NONE = "💊 %s không có cữ thuốc nào.";
    public static final String PART_LINE = "\n• %s · %s";
    public static final String NEXT = "⏰ Cữ tiếp theo: %s lúc %s.";
    public static final String REPORT = "💊 %s: uống %d, bỏ hoặc quên %d, chưa trả lời %d.%s";
    public static final String REPORT_NONE = "💊 %s chưa có liều nào được nhắc.";
    public static final String REPORT_LINE = "\n• %s %s · %s";
    public static final String TODAY = "Hôm nay";
    public static final String YESTERDAY = "Hôm qua";
    public static final String THIS_WEEK = "Tuần này";
    public static final String STATUS_TAKEN = "đã uống";
    public static final String STATUS_SKIPPED = "bỏ hoặc quên";
    public static final String STATUS_DUE = "chưa trả lời";
    public static final String EXPENSE_COMMAND = "chi mua %s %d đồng";

    private MedicineMessages() {
    }
}
