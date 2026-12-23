package vn.botnhacviec.weatheralert.constants;

public final class WeatherAlertMessages {

    // ---- nhắc theo thời tiết
    public static final String RULE_ADDED = "🌦 Được. %s\nMình xem dự báo ở %s. Đổi nơi thì nhắn “mình ở Đà Nẵng”.";
    public static final String RULE_CHANGED = "🌦 Đã sửa. %s";
    public static final String RULE = "%s: %s thì nhắc “%s”%s.";
    public static final String RULE_NOTE = " (%s)";
    public static final String WHEN_DAILY = "Mỗi ngày lúc %s mình xem dự báo";
    public static final String WHEN_WEEKDAYS = "Thứ 2 tới thứ 6 lúc %s mình xem dự báo";
    public static final String WHEN_EVENING = "Mỗi tối %s mình xem dự báo hôm sau";
    public static final String WHEN_DAY = "%s lúc %s mình xem dự báo";
    public static final String WHEN_DAY_EVENING = "Tối hôm trước ngày %s lúc %s mình xem dự báo";
    public static final String UNTIL = ", tới hết %s";
    public static final String ELSE_NEXT = "; trời không thuận thì dời sang hôm sau";
    public static final String TELL = "; không có gì cũng báo một câu";
    public static final String RAIN = "có mưa (từ %d%%)";
    public static final String DRY = "trời không mưa (dưới %d%%)";
    public static final String HEAT = "nóng từ %d°C";
    public static final String COLD = "lạnh từ %d°C trở xuống";
    public static final String WIND = "gió từ %d km/h";
    public static final String LIMIT = "Mình theo dõi tối đa %d lời nhắc theo thời tiết. Nhắn “đang bật những cái nào” để xem và bỏ bớt.";
    public static final String LIST = "🌦 Đang bật:%s";
    public static final String LIST_LINE = "\n• %s";
    public static final String LIST_NONE = "Chưa bật lời nhắc nào theo thời tiết. Ví dụ “mai mưa thì nhắc mình mang áo mưa”.";
    public static final String REMOVED = "Đã tắt %s.";
    public static final String REMOVED_ONE = "lời nhắc “%s” khi %s";
    public static final String REMOVED_ALL = "mọi lời nhắc theo thời tiết";
    public static final String PLACE_SET = "📍 Từ giờ mình xem dự báo ở %s.";
    public static final String PLACE_UNKNOWN = "Mình chưa tra được nơi “%s” lúc này. Bạn thử tên tỉnh, thành phố, ví dụ “mình ở Đà Nẵng”.";
    public static final String AIR = "Mình chưa có nguồn số liệu về ô nhiễm không khí nên chưa báo được phần này.";
    public static final String FORECAST_COMMAND = "thời tiết %s";
    public static final String REMIND_COMMAND = "nhắc mình %s lúc %s ngày %s";

    public static final String FIRED_RAIN = "🌧 %s ở %s khả năng mưa %d%%%s. Nhớ %s nhé.";
    public static final String FIRED_SPELL = ", khoảng %dh–%dh";
    public static final String FIRED_DRY = "⛅ %s ở %s ít khả năng mưa (%d%%). Nhớ %s nhé.";
    public static final String FIRED_HEAT = "🥵 %s ở %s nóng tới %d°C. Nhớ %s nhé.";
    public static final String FIRED_COLD = "🥶 %s ở %s lạnh xuống %d°C. Nhớ %s nhé.";
    public static final String FIRED_WIND = "💨 %s ở %s gió tới %d km/h. Nhớ %s nhé.";
    public static final String NOT_FIRED = "🌤 %s ở %s không có gì đáng lo: mưa %d%%, %d–%d°C. Khỏi %s.";
    public static final String MOVED = "🌧 %s trời không thuận để %s (mưa %d%%). Mình xem lại vào hôm sau.";
    public static final String TODAY = "Hôm nay";
    public static final String TOMORROW = "Ngày mai";

    // ---- báo sắp mưa
    public static final String ALERT_ON = "☔ Được. Trước giờ ra đường %s mình xem dự báo, thấy sắp mưa thì báo.%s";
    public static final String ALERT_CHANGED = "☔ Đã sửa. Báo trước %s%s.%s";
    public static final String ALERT_HEAVY = ", chỉ khi mưa to";
    public static final String ALERT_VEHICLE = ", bạn đi %s";
    public static final String TIME_LINE = "\n• %s %s%s%s";
    public static final String TIME_DAYS = " (%s)";
    public static final String TIME_PLACE = " · %s";
    public static final String LEAVE = "Đi lúc";
    public static final String RETURN = "Về lúc";
    public static final String EXTRA = "Ra ngoài lúc";
    public static final String TRIP = "Chuyến đi lúc";
    public static final String WEEKDAYS = "thứ 2–6";
    public static final String EVERY_DAY = "hằng ngày";
    public static final String ALERT_OFF = "Đã tắt báo mưa trước giờ ra đường. Bật lại bằng “bật báo mưa”.";
    public static final String ALERT_NONE = "Chưa bật báo mưa. Ví dụ “mình đi làm 7h30 về 17h30, sắp mưa thì báo”.";
    public static final String ALERT_SKIP = "Được, %s mình không báo mưa.";
    public static final String ALERT_ONCE = "☔ Riêng %s mình tính giờ về là %s.";
    public static final String ALERT_ADDED = "☔ Đã thêm lúc %s.%s";
    public static final String STOP_COMMAND = "nhắc mình xem trời tạnh mưa chưa lúc %dh %s";
    public static final String TRIP_ADDED = "🧳 Được. %s mình xem mưa ở %s%s rồi báo bạn.";
    public static final String TRIP_WHEN = " lúc %s";
    public static final String TRIP_MOVED = "🧳 Đã dời sang %s.";
    public static final String TRIP_REMOVED = "Đã bỏ theo dõi mưa cho chuyến đi.";
    public static final String TRIP_RETURN = "🧳 Đã ghi về %s, mình xem mưa cả ngày về.";
    public static final String TRIP_NOTE = "🧳 Đã ghi: %s.";
    public static final String TRIP_EVENING = "🧳 Được, tối hôm trước mình báo.";
    public static final String ROUTE = "Mình chỉ xem được mưa ở một nơi cho mỗi lần, chưa xem dọc đường. Bạn nhắn tên từng nơi, ví dụ “Bảo Lộc mai có mưa không”.";
    public static final String ASK_CHANNEL = "Mình nhắn ở kênh chính đang dùng. Muốn đổi kênh, vào /caidat.";
    public static final String ASK_HEAT = "Nắng nóng thì dùng lời nhắc riêng, ví dụ “ngày nào trên 37 độ thì nhắc mình uống nước”.";
    public static final String CANNOT_SEND = "Mình chưa nhắn hộ cho người khác được. Bạn chuyển tiếp tin này giúp nhé.";
    public static final String WARN = "☔ %s nữa bạn %s mà dự báo ở %s có mưa %d%%%s.%s";
    public static final String WARN_HEAVY = ", có thể mưa to";
    public static final String WARN_LEAVE = "ra khỏi nhà";
    public static final String WARN_RETURN = "về";
    public static final String WARN_EXTRA = "ra ngoài";
    public static final String WARN_TRIP = "đi";
    public static final String WARN_BIKE = " Nhớ mang áo mưa.";
    public static final String WARN_WALK = " Nhớ mang ô.";
    public static final String WELCOME = "👌";
    public static final String FEEDBACK_WRONG = "Cảm ơn bạn. Dự báo theo giờ có lúc sai, nhất là mưa rào. Mình ghi lại; nếu báo nhầm nhiều, nhắn “mưa to mới báo”.";
    public static final String FEEDBACK_LATE = "Cảm ơn bạn. Mình báo sớm hơn từ lần sau: trước %s.";
    public static final String RAIN_ENDS = "🌧 Dự báo ở %s mưa khoảng %dh–%dh.";
    public static final String NO_RAIN = "🌤 Dự báo ở %s từ giờ tới tối ít khả năng mưa (cao nhất %d%%).";
    public static final String INTENSITY = "🌧 Dự báo ở %s cao nhất %s mm mỗi giờ, %s.";
    public static final String IS_HEAVY = "mưa to";
    public static final String IS_LIGHT = "mưa nhỏ hoặc vừa";
    public static final String DRY_WINDOW = "🌤 Ở %s khoảng %dh–%dh còn ít mưa, đi lúc đó đỡ ướt hơn.";
    public static final String NO_DRY_WINDOW = "🌧 Từ giờ tới tối ở %s giờ nào cũng có khả năng mưa. Bạn mang áo mưa nhé.";
    public static final String ADVICE = "🎒 Ở %s %s: %d–%d°C, mưa %d%%. Nên mang %s.";
    public static final String BRING_RAIN = "áo mưa hoặc ô";
    public static final String BRING_WARM = "áo khoác ấm";
    public static final String BRING_SUN = "mũ, kem chống nắng và nước";
    public static final String BRING_LIGHT = "đồ như bình thường";
    public static final String TEMPERATURE = "🌡 Ở %s %s: %d–%d°C.";
    public static final String NO_FORECAST = "Mình chưa lấy được dự báo thời tiết lúc này. Bạn thử lại sau ít phút nhé.";

    private WeatherAlertMessages() {
    }
}
