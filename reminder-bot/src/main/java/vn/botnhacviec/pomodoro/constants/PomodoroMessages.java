package vn.botnhacviec.pomodoro.constants;

public final class PomodoroMessages {

    public static final String STARTED = "🍅 Bắt đầu %s: %s, xong lúc %s.%s\nNhắn “tạm dừng”, “còn bao lâu nữa” hoặc “dừng”.";
    public static final String ROUNDS = " Tất cả %d hiệp, nghỉ giữa %s.";
    public static final String CHANGED = "🍅 Đã đổi: %s · %s · hiệp %d/%d · nghỉ giữa %s. Hiệp này xong lúc %s.";
    public static final String DEFAULT_TASK = "tập trung";
    public static final String LEFT = "⏳ %s: còn %s, hiệp %d/%d.";
    public static final String LEFT_REST = "☕ Đang nghỉ, còn %s nữa vào hiệp %d/%d.";
    public static final String LEFT_PAUSED = "⏸ Đang tạm dừng %s, còn %s. Nhắn “chạy tiếp”.";
    public static final String LEFT_NONE = "Hiện không có hiệp nào đang chạy. Ví dụ “tập trung 25 phút viết báo cáo”.";
    public static final String PAUSED = "⏸ Đã tạm dừng, còn %s. Nhắn “chạy tiếp” khi quay lại.";
    public static final String RESUMED = "▶️ Chạy tiếp %s, xong lúc %s.";
    public static final String STOPPED = "⏹ Đã dừng %s.%s";
    public static final String COUNTED = " Đã ghi %s tập trung.";
    public static final String FINISHED = "✅ Xong sớm %s, đã ghi %s tập trung.";
    public static final String MUTED = "🤫 Được. Mình chỉ nhắn khi hết giờ, không thêm câu nào khác. Lời nhắc bạn đã đặt vẫn tới đúng giờ.";
    public static final String TIME_UP = "🔔 Hết giờ %s, hiệp %d/%d.%s";
    public static final String TIME_UP_REST = " Nghỉ %s nhé, hết giờ nghỉ mình gọi.";
    public static final String TIME_UP_LAST = " Nhắn “làm hiệp nữa”, “nghỉ 10 phút rồi tiếp” hoặc “thôi hôm nay đủ rồi”.";
    public static final String REST_OVER = "🍅 Hết giờ nghỉ. Hiệp %d/%d %s bắt đầu, xong lúc %s.";
    public static final String RESTING = "☕ Nghỉ %s, tới %s mình gọi vào hiệp mới.";
    public static final String END_DAY = "👏 Hôm nay bạn tập trung được %s. Nghỉ ngơi nhé.";
    public static final String DISCARDED = "Đã bỏ hiệp vừa rồi (%s) khỏi thống kê.";
    public static final String DISCARD_NONE = "Chưa có hiệp nào được ghi để bỏ.";
    public static final String DISTRACTED = "Không sao. Muốn bỏ hiệp vừa rồi khỏi thống kê thì nhắn “đừng tính hiệp vừa rồi”, muốn làm lại thì nhắn “làm hiệp nữa”.";
    public static final String REPORT = "📈 %s: %s, %d hiệp.%s";
    public static final String REPORT_NONE = "📈 %s chưa có hiệp nào.";
    public static final String REPORT_LINE = "\n• %s · %s";
    public static final String TODAY = "Hôm nay";
    public static final String YESTERDAY = "Hôm qua";
    public static final String THIS_WEEK = "Tuần này";
    public static final String ALL = "Từ trước tới giờ";
    public static final String GOAL_SET = "🎯 Mục tiêu mỗi ngày: %s. Hôm nay đã được %s.";
    public static final String GOAL_OFF = "Đã tắt mục tiêu tập trung.";
    public static final String GOAL_REACHED = "🎯 Đạt rồi: %s / %s.";
    public static final String GOAL_LEFT = "🎯 Chưa đạt: %s / %s, còn %s.";
    public static final String GOAL_NONE = "Bạn chưa đặt mục tiêu. Ví dụ “đặt mục tiêu mỗi ngày 2 tiếng”. Hôm nay đã được %s.";
    public static final String BEST_HOUR = "📈 Bạn tập trung nhiều nhất khoảng %dh–%dh, tổng %s.";
    public static final String BEST_HOUR_NONE = "Chưa đủ dữ liệu để biết giờ nào bạn tập trung tốt nhất.";

    private PomodoroMessages() {
    }
}
