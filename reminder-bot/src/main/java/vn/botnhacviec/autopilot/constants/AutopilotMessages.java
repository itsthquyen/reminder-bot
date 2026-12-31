package vn.botnhacviec.autopilot.constants;

import vn.botnhacviec.feature.constants.NoticeTopic;

import java.util.Map;

/** Câu chữ của bảng bật tắt và câu hỏi khi người dùng lâu không bấm gì. */
public final class AutopilotMessages {

    public static final String ALL_ON = "🤖 Đã bật tự động. Từ giờ mình tự gửi, bạn không cần nhắn gì:";
    public static final String ALL_OFF = "🔕 Đã tắt mọi tin tự gửi. Lời nhắc bạn tự đặt vẫn chạy như thường.";
    public static final String PANEL = "🤖 Những việc mình tự làm:";
    public static final String LINE = "\n%s %s · %s";
    public static final String IS_ON = "✅";
    public static final String IS_OFF = "▫️";
    public static final String HINT = "\n\nBấm vào từng mục để bật hoặc tắt.";
    public static final String TURN_ALL_ON = "Bật hết";
    public static final String TURN_ALL_OFF = "Tắt hết";

    public static final Map<NoticeTopic, String> TIMES = Map.of(NoticeTopic.NEWS, "Ba ngày liền mình gửi bản gom tin nóng",
            NoticeTopic.WEEKLY, "Ba tuần liền mình gửi tổng kết tuần", NoticeTopic.MONTHLY, "Ba tháng liền mình gửi tổng kết tháng");
    public static final String STILL_WANT = "🤔 %s mà không thấy bạn bấm gì. Bạn còn muốn nhận không? Mình chỉ hỏi một lần này.";
    public static final String INVITE = "🤖 Mình còn tự làm được mấy việc này, bật một lần là xong:";
    public static final String INVITE_LINE = "\n• %s · %s";
    public static final String INVITE_ONCE = "\nMình chỉ hỏi một lần. Lúc nào muốn thì nhắn “tự động”.";
    public static final String INVITE_ALL = "✅ Bật hết";
    public static final String INVITE_PICK = "Chọn từng mục";
    public static final String INVITE_NO = "Không cần";
    public static final String DECLINED = "Được, mình không hỏi lại. Lúc nào muốn thì nhắn “tự động”.";
    public static final String KEEP_BUTTON = "👍 Vẫn gửi";
    public static final String STOP_BUTTON = "🔕 Tắt";
    public static final String BIG_BUTTON = "🚨 Chỉ tin lớn";
    /** Câu lệnh có sẵn của phần tin nóng. */
    public static final String BIG_COMMAND = "tin hot chỉ báo tin lớn";
    public static final String KEPT = "👍 Được, mình vẫn gửi và không hỏi lại nữa.";
    public static final String STOPPED = "🔕 Đã tắt “%s”. Muốn nhận lại thì nhắn “tự động”.";

    private AutopilotMessages() {
    }
}
