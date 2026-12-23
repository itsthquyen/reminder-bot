package vn.botnhacviec.calendarfeed.constants;

public final class CalendarFeedMessages {

    public static final String LINK = "📅 Đường dẫn lịch riêng của bạn:\n%s\n\niPhone: Cài đặt › Ứng dụng › Lịch › Tài khoản lịch › Thêm tài khoản › Khác › Thêm lịch đã đăng ký, rồi dán vào.\nGoogle: mở calendar.google.com trên máy tính › Lịch khác › Từ URL.\n\nChỉ xem một chiều, và máy tự cập nhật sau vài giờ, nên bot vẫn là nơi nhắc đúng giờ. Ai có đường dẫn đều xem được, đừng gửi cho người lạ.";
    public static final String ONE = "📅 Mở đường dẫn này trên điện thoại để thêm “%s” vào lịch:\n%s\nĐường dẫn dùng được trong %d giờ.";
    public static final String RANGE = "📅 Mở đường dẫn này để thêm các lịch %s vào điện thoại:\n%s\nĐường dẫn dùng được trong %d giờ.";
    public static final String NO_REMINDER = "Bạn chưa có lịch nào sắp tới để thêm vào điện thoại.";
    public static final String THIS_WEEK = "trong 7 ngày tới";
    public static final String SHARE = "\nBạn chuyển tiếp đường dẫn cho %s, bot không tự gửi cho người khác.";
    public static final String ROTATED = "🔁 Đã đổi. Đường dẫn cũ không dùng được nữa. Đường dẫn mới:\n%s\nBạn thêm lại vào điện thoại giúp mình.";
    public static final String REVOKED = "Đã tắt. Đường dẫn lịch không còn dùng được. Lịch đã tải về máy, bạn xóa trong ứng dụng Lịch.";
    public static final String TITLES_OFF = "Được, lịch trên điện thoại chỉ hiện chữ “Bận”, không hiện nội dung.";
    public static final String TITLES_ON = "Được, lịch trên điện thoại hiện đủ tên việc.";
    public static final String TIMETABLE_ON = "Đã cho cả thời khóa biểu và ca làm vào đường dẫn lịch.";
    public static final String MEDICINE_OFF = "Được, lịch uống thuốc không còn trong đường dẫn lịch.";
    public static final String STATUS_NONE = "Bạn chưa nối lịch với điện thoại. Nhắn “cho mình đường dẫn lịch” để bắt đầu.";
    public static final String STATUS = "📅 Đường dẫn lịch đang bật từ %s. %s Mình không biết có mấy máy đang dùng.";
    public static final String READ_AT = "Lần cuối có máy tới đọc: %s.";
    public static final String NEVER_READ = "Chưa có máy nào tới đọc.";
    public static final String BUSY = "Bận";
    public static final String CALENDAR_NAME = "Bot nhắc việc";
    public static final String START = "📅 Được. Mình tạo một đường dẫn lịch riêng cho bạn; thêm một lần vào %s là các lịch tự hiện. Nhắn “cho mình đường dẫn” để lấy.";
    public static final String ASK_ONLY_WORK = "Mình chưa tách lịch công việc và lịch riêng. Nếu ngại lộ, nhắn “chỉ hiện chữ bận thôi”.";
    public static final String ASK_PAUSE = "Mình chưa tạm ngưng theo ngày được. Bạn muốn tắt hẳn thì nhắn “tắt nối lịch đi”, sau bật lại bằng “cho mình đường dẫn”.";
    public static final String LEFT_IN_BOT = "Được, để trong bot. Tới giờ mình vẫn nhắc.";

    public static final String HELP_DELAY = "Điện thoại tự hỏi lịch mới theo chu kỳ của nó: iPhone chỉnh được trong Cài đặt › Lịch › Tìm nạp dữ liệu mới, còn Google thường mất vài giờ tới một ngày. Bot vẫn nhắc đúng giờ.";
    public static final String HELP_ONE_WAY = "Lịch này chỉ xem một chiều: sửa hay xóa trên điện thoại thì bot không biết. Muốn đổi, bạn nhắn cho bot.";
    public static final String HELP_LUNAR = "Có. Lịch âm được đổi sẵn thành ngày dương cho 12 tháng tới.";
    public static final String HELP_PRIVACY = "Đúng, ai có đường dẫn đều xem được. Lộ thì nhắn “đổi link khác”, hoặc “chỉ hiện chữ bận thôi” để không lộ nội dung.";
    public static final String HELP_SHARE = "Được, máy nào thêm đường dẫn này cũng xem được. Người đó sẽ thấy mọi lịch của bạn, nên cân nhắc trước khi gửi.";
    public static final String HELP_DEVICE = "Một đường dẫn dùng được cho nhiều máy: iPhone, Android qua Google Calendar, Outlook. Bạn dán cùng đường dẫn đó vào máy kia.";
    public static final String HELP_ERROR = "Bạn thử sao chép lại đủ cả đường dẫn, không thiếu ký tự cuối. Vẫn lỗi thì nhắn “đổi link khác” để lấy đường dẫn mới.";
    public static final String HELP_TIMEZONE = "Giờ trong lịch được ghi theo giờ chuẩn quốc tế, máy tự đổi ra giờ địa phương. Bị lệch thì kiểm tra múi giờ của điện thoại và múi giờ trong /caidat của bot.";
    public static final String HELP_DUPLICATE = "Có thể bạn vừa thêm đường dẫn, vừa thêm lẻ từng lịch. Bạn xóa bớt bản thêm lẻ trong ứng dụng Lịch.";
    public static final String HELP_NEW_DEVICE = "Trên máy mới, thêm lại đường dẫn là xong. Nhắn “gửi lại link” để lấy.";
    public static final String HELP_REMOVE = "iPhone: Cài đặt › Ứng dụng › Lịch › Tài khoản lịch › chọn lịch này › Xóa tài khoản. Google: mở Lịch trên máy tính › Cài đặt › chọn lịch này › Hủy đăng ký.";

    private CalendarFeedMessages() {
    }
}
