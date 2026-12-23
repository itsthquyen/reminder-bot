package vn.botnhacviec.voicereply.constants;

public final class VoiceMessages {

    public static final String ON = "🔊 Được, từ giờ mình đọc câu trả lời.";
    public static final String OFF = "🔇 Đã tắt giọng nói.";
    public static final String NOT_READY = " Nhưng máy chủ chưa cài giọng đọc nên mình vẫn nhắn chữ. Khi chủ bot cài xong là tự chạy.";
    public static final String SPEED_FAST = "🔊 Được, đọc nhanh hơn.";
    public static final String SPEED_SLOW = "🔊 Được, đọc chậm lại.";
    public static final String VOLUME_LOUD = "🔊 Được, to hơn.";
    public static final String VOLUME_QUIET = "🔉 Được, nhỏ lại.";
    public static final String ONE_VOICE = "🔊 Hiện chỉ có một giọng nữ miền Bắc. Có thêm giọng khác mình sẽ cho chọn.";
    public static final String MODE_REPLY = "🔊 Được, chỉ đọc khi bạn gửi tin thoại.";
    public static final String MODE_ALWAYS = "🔊 Được, câu nào mình cũng đọc.";
    public static final String MODE_MORNING = "🔊 Được, tới trưa thì đọc, sau đó nhắn chữ.";
    public static final String WITH_TEXT = "🔊 Mình luôn gửi kèm chữ, phòng khi bạn không nghe được.";
    public static final String NOT_IN_GROUP = "🔇 Trong nhóm mình không bao giờ đọc thành tiếng.";
    public static final String SHORT = "🔊 Được, mỗi lần chỉ đọc ý đầu, phần còn lại bạn xem chữ.";
    public static final String HIDE_AMOUNT = "🔊 Được, gặp số tiền mình đọc là “số tiền đã nhắn”.";
    public static final String STATUS_ON = "🔊 Đang bật.";
    public static final String STATUS_OFF = "🔇 Đang tắt. Nhắn “bật giọng nói” để bật.";
    public static final String HELP_QUALITY = "🔊 Giọng đọc chạy ngay trên máy chủ của bot nên nghe hơi máy. Giọng tự nhiên hơn phải gửi chữ ra dịch vụ ngoài, mình không làm vậy.";
    public static final String HELP_PRIVACY = "🔊 Chữ được đọc ngay trên máy chủ của bot, không gửi ra ngoài. Người đứng gần bạn thì vẫn nghe được nếu mở loa. Mật khẩu, mã PIN, ghi chú khóa mình không đọc.";
    public static final String HELP_SAVE = "🔊 Tin thoại nằm trong khung chat, bạn bấm giữ rồi chọn lưu là được.";
    public static final String SENSITIVE = "🔒 Mình không đọc mật khẩu, mã hay số tài khoản thành tiếng, sợ người bên cạnh nghe được.";
    public static final String LOCKED = "🔒 Ghi chú khóa thì mình không đọc thành tiếng. Bạn mở khóa rồi xem chữ nhé.";
    public static final String ONLY_VIETNAMESE = "Giọng này chỉ đọc tiếng Việt.";
    public static final String STOPPED = "🔇 Được, dừng.";
    public static final String AS_TEXT = "Được, mình nhắn chữ thôi.\n\n%s";
    public static final String AS_TEXT_ONLY = "Được, mình nhắn chữ thôi.";
    public static final String NOTHING_READ = "Mình chưa đọc gì. Bạn nhắn “đọc lịch hôm nay” thử nhé.";
    public static final String SKIPPED = "🔊 Được, bỏ qua phần đó.";
    public static final String CONTINUED = "🔊 Tin thoại đọc trọn một lượt, bạn bấm nghe tiếp ở tin trên nhé.";
    public static final String SCHEDULED = "⏰ Đã đặt, mỗi ngày %s mình nhắc bạn nghe %s. Tới giờ bạn nhắn “đọc %s”.";
    public static final String SCHEDULE_TEXT = "Nghe %s, nhắn “đọc %s”";
    public static final String NO_WORK = "Hôm nay không còn việc nào trong lịch.";
    public static final String WORK_DONE = "✅ Đã đánh dấu xong: %s.";
    public static final String EMPTY_LIST = "🛒 Danh sách đi chợ đang trống.";
    public static final String REPEATED = "🔊 %s";

    // ---- chữ dùng khi đọc
    public static final String HIDDEN_AMOUNT = "số tiền đã nhắn";
    public static final String DONG = " đồng";
    public static final String MONTH = " tháng ";
    public static final String DAY = "ngày ";
    public static final String HOUR = " giờ";
    public static final String PERCENT = " phần trăm";
    public static final String DEGREE = " độ";
    public static final String MINUS = "âm ";

    private VoiceMessages() {
    }
}
