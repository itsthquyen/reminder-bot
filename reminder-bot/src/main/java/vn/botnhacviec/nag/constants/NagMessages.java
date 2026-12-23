package vn.botnhacviec.nag.constants;

public final class NagMessages {

    public static final String CREATED = "✅ Đã đặt nhắc: %s\n⏰ %s\n🔔 Chưa thấy bạn xong thì nhắc lại mỗi %s, tối đa %d lần.";
    public static final String ON = "🔔 Đã bật nhắc tới khi xong cho “%s”: mỗi %s, tối đa %d lần. Bấm Xong hoặc nhắn “xong rồi” là dừng.";
    public static final String OFF = "Đã tắt nhắc tới khi xong cho “%s”. Lịch vẫn giữ, mình chỉ nhắc một lần.";
    public static final String DONE = "✅ Đã xong “%s”. Mình thôi nhắc nhé.";
    public static final String SNOOZED = "⏰ Được, %s nữa mình nhắc lại “%s”.";
    public static final String SNOOZED_TO = "⏰ Được, %s mình nhắc lại “%s”.";
    public static final String AGAIN = "🔔 Nhắc lại lần %d: %s\nXong thì bấm nút, hoặc nhắn “xong rồi”.";
    public static final String GAVE_UP = "Mình đã nhắc “%s” %d lần nên tạm dừng. Khi nào xong thì nhắn mình nhé.";
    public static final String ASK_DONE = "“%s” đã xong chưa? Nhắn “xong rồi”, “15 phút nữa” hoặc “đừng nhắc nữa”.";
    public static final String ASK_LESS = "“%s” đang nhắc mỗi %s. Bạn muốn giãn ra bao nhiêu phút? Ví dụ “30 phút một lần”, hoặc “đừng nhắc nữa”.";
    public static final String ASK_HOW_LONG = "Bao lâu nữa mình nhắc lại “%s”? Ví dụ “30 phút nữa”.";
    public static final String NONE_ON = "Chưa có lịch nào bật nhắc tới khi xong. Đặt lịch rồi nhắn “nhắc tới khi xong” là được.";
    public static final String LIST = "🔔 Đang nhắc tới khi xong:";
    public static final String LIST_LINE = "\n• %s · mỗi %s";
    public static final String LIST_COUNT = " · đã nhắc %d lần";
    public static final String DEFAULT_ON = "🔔 Từ giờ lịch nào mình cũng nhắc lại mỗi %s tới khi bạn xong. Tắt bằng “thôi nhắc dai mặc định”.";
    public static final String DEFAULT_OFF = "Đã tắt. Lịch mới chỉ nhắc một lần.";
    public static final String DEFAULT_MINUTES = "Đã đặt khoảng nhắc lại mặc định là %s.";
    public static final String QUIET_NIGHT = "Được, từ 22:00 đến 06:00 mình không nhắc lại. Sáng ra mình nhắc tiếp.";
    public static final String WHICH = "Bạn muốn nhắc tới khi xong cho lịch nào? Nhắn tên việc, ví dụ “cái họp nhóm nhắc dai”.";
    public static final String NEED_TIME = "Nhắc “%s” lúc nào? Nhắn lại cả giờ giúp mình, ví dụ “nhắc dai %s 8h tối”.";

    private NagMessages() {
    }
}
