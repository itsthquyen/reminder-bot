package vn.botnhacviec.healthmetric.constants;

public final class HealthMessages {

    public static final String MILLILITRES = "%d ml";
    public static final String LITRES = "%s lít";
    public static final String ADDED = "📝 Đã ghi %s%s: %s%s.";
    public static final String OF = " của %s";
    public static final String CHANGE = " (%s %s so với lần trước)";
    public static final String UP = "tăng";
    public static final String DOWN = "giảm";
    public static final String WATER_ADDED = "💧 Đã ghi %s. Hôm nay được %s%s.";
    public static final String WATER_GOAL = " / %s";
    public static final String WATER_REACHED = " / %s, đủ rồi 👏";
    public static final String IMPLAUSIBLE = "%s %s có vẻ gõ nhầm nên mình chưa ghi. Bạn nhắn lại giúp mình.";
    public static final String EDITED = "📝 Đã sửa %s thành %s.";
    public static final String DELETED = "Đã xóa số vừa ghi: %s %s.";
    public static final String NOTHING = "Chưa có số đo nào vừa ghi.";
    public static final String PERSON_SET = "📝 Đã ghi số này là của %s.";
    public static final String TIME_SET = "📝 Đã ghi lúc đo là %s.";
    public static final String ASK_DOCTOR = "Bot chỉ ghi số, không đánh giá được cao thấp hay bệnh. Bạn hỏi bác sĩ giúp mình. Nếu đau ngực, khó thở, yếu liệt hay ngất, gọi 115 ngay.";
    public static final String REPORT = "📈 %s%s, %s: %d lần đo.\nMới nhất %s · trung bình %s · thấp nhất %s · cao nhất %s%s";
    public static final String REPORT_NONE = "📈 %s%s, %s: chưa có số nào.";
    public static final String TREND = "\nTừ %s tới %s: %s %s.";
    public static final String TREND_SAME = "\nTừ %s tới %s: không đổi.";
    public static final String WATER_REPORT = "💧 %s uống %s%s.";
    public static final String WATER_LEFT = "💧 Còn thiếu %s để đủ %s.";
    public static final String WATER_DONE = "💧 Hôm nay đủ %s rồi.";
    public static final String WATER_NO_GOAL = "💧 Hôm nay uống %s. Bạn chưa đặt mục tiêu; ví dụ “mục tiêu ngày uống 2 lít nước”.";
    public static final String LAST = "📝 %s%s lần gần nhất: %s, lúc %s.";
    public static final String WEIGHT_GOAL = "🎯 Mục tiêu cân nặng: %s.%s";
    public static final String WEIGHT_LEFT = " Còn %s nữa.";
    public static final String WEIGHT_REACHED = " Bạn đã đạt.";
    public static final String WEIGHT_NO_GOAL = "Bạn chưa đặt mục tiêu cân nặng. Ví dụ “mục tiêu xuống 60kg”.";
    public static final String WATER_GOAL_SET = "🎯 Mục tiêu mỗi ngày: %s. Mỗi lần uống nhắn “uống 1 ly”.";
    public static final String WATER_TRACK = "💧 Được. Mỗi lần uống bạn nhắn “uống 1 ly” hoặc “500ml”, mình cộng lại. Một ly mình tính %s.";
    public static final String CUP = "💧 Từ giờ một ly là %s.";
    public static final String QUIET = "💧 Được, sau 21h không nhắc uống nước.";
    public static final String REMIND_ON = "💧 Mình nhắc uống nước mỗi %s, từ 8h tới 21h.";
    public static final String REMIND_OFF = "💧 Đã tắt nhắc uống nước.";
    public static final String REMIND_TEXT = "Uống nước";
    public static final String CHART = "Biểu đồ số đo chưa có trong chat. Đây là các số gần nhất:%s";
    public static final String EXPORT = "📋 Số đo để gửi bác sĩ, %s:%s\n\nBạn chuyển tiếp tin này là được.";
    public static final String EXPORT_LINE = "\n• %s · %s%s: %s";
    public static final String PERSON_NONE = "Chưa ghi số đo nào của %s. Ví dụ “huyết áp của %s 120/80”.";
    public static final String TODAY_START = "Hôm nay";
    public static final String TODAY = "hôm nay";
    public static final String THIS_WEEK = "tuần này";
    public static final String THIS_MONTH = "tháng này";
    public static final String LAST_MONTH = "tháng trước";
    public static final String LAST_WEEK = "tuần trước";
    public static final String ALL_TIME = "từ trước tới giờ";
    public static final String ASK_MONEY = "“%s” là tiền hay số đo? Số đo thì ghi kèm đơn vị, ví dụ “65kg”; tiền thì nhắn “ăn sáng %s”.";

    private HealthMessages() {
    }
}
