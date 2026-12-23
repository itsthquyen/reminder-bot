package vn.botnhacviec.bankfeed.constants;

public final class BankFeedMessages {

    public static final String EVENT_OUT = "🏦 %s vừa trừ %s\n%s\nGhi vào %s nhé?";
    public static final String EVENT_IN = "🏦 %s vừa nhận %s\n%s\nĐây là tiền gì? Ví dụ “tiền lương”, “nó trả nợ đó”, hoặc “bỏ qua”.";
    public static final String ALERT = "🏦 Tin báo của ngân hàng: %s %s, ngày %s%s.\nGhi vào sổ thu chi nhé? Mình không lưu số dư trong tin.";
    public static final String ALERT_CONTENT = ", nội dung “%s”";
    public static final String ALERT_YES = "✅ Ghi khoản %s";
    public static final String ALERT_LABEL = "giao dịch ngân hàng";
    public static final String UNKNOWN_CATEGORY = "nhóm nào";
    public static final String ACCEPT_BUTTON = "Ghi %s";
    public static final String ACCEPT_ANY_BUTTON = "Ghi thu";
    public static final String SKIP_BUTTON = "Bỏ qua";
    public static final String ACCEPTED = "✅ Đã ghi %s %s: %s%s.";
    public static final String OUT = "chi";
    public static final String INCOME = "thu";
    public static final String IN_CATEGORY = ", nhóm %s";
    public static final String SKIPPED = "Được, mình bỏ qua khoản %s.";
    public static final String AS_DEBT = "📒 Đã ghi %s nợ bạn %s.";
    public static final String AS_OWE = "📒 Đã ghi bạn nợ %s %s, nhớ chuyển trả.";
    public static final String DEBT_PAID = "📒 Đã trừ %s vào khoản nợ với %s.";
    public static final String DEBT_NONE = "📒 Sổ chưa có khoản nợ nào với %s nên mình chưa trừ được. Bạn ghi khoản nợ trước, hoặc nhắn tên nhóm để ghi như bình thường.";
    public static final String DEBT_WHO = "Trả nợ cho ai? Ví dụ “trả nợ Lan đó”.";
    public static final String TRANSFER = "Được, chuyển giữa hai ví của bạn nên không tính là chi.";
    public static final String SPLIT = "✅ Đã ghi phần bạn %s, và %s nợ bạn %s.";
    public static final String REFUND = "✅ Đã ghi hoàn tiền %s.";
    public static final String REFUND_LABEL = "hoàn tiền";
    public static final String EXPLAIN = "🏦 %s, ngày %s, %s %s.\nNội dung ngân hàng ghi: “%s”.";
    public static final String LATER = "Được, mình giữ lại. Nhắn “còn mấy khoản chưa duyệt” để xem.";
    public static final String PENDING = "🏦 Còn %d khoản chờ duyệt:%s";
    public static final String PENDING_LINE = "\n• %s %s %s: %s";
    public static final String PENDING_NONE = "🏦 Không còn khoản nào chờ duyệt.";
    public static final String RULE = "🏦 Được, từ giờ %s mình gợi ý nhóm %s.";
    public static final String CATEGORY_CHANGED = "✅ Đã đổi sang nhóm %s.";
    public static final String DELETED = "Đã xóa khoản vừa ghi. Giao dịch trở lại chờ duyệt.";
    public static final String WHOSE = "Giữ hộ %s thì có tính là bạn nợ không? Có thì nhắn “chuyển nhầm, mình phải trả lại”, không thì “bỏ qua”.";
    public static final String NOTHING_WAITING = "Không có giao dịch nào đang chờ.";
    public static final String MORNING = "🏦 Đêm qua có %d giao dịch:%s\nNhắn “còn mấy khoản chưa duyệt” để duyệt từng khoản.";

    public static final String DISABLED = "🏦 Phần tự nhận giao dịch %s đang tắt, chủ bot chưa bật. Trong lúc chờ, bạn nhập sao kê được: nhắn “nhập sao kê”.";
    public static final String CONNECT = "🏦 Để nối %s, bạn tự đăng ký ở sepay.vn, thêm tài khoản, rồi tạo webhook kiểu HMAC-SHA256 với:\n• Địa chỉ: %s\n• Khóa bí mật: %s\n\nHai dòng này chỉ hiện một lần, đừng đưa cho ai. Mỗi giao dịch mình hỏi bạn trước khi ghi. Loại “chỉ tiền ra” hiện SePay chỉ hỗ trợ vài ngân hàng, bạn xem trang của họ.";
    public static final String HELP_PRIVACY = "🏦 SePay sẽ thấy biến động tài khoản bạn nối, vì họ là bên đọc rồi báo cho bot. Bot chỉ nhận số tiền và nội dung, lưu dạng mã hóa. Bạn không muốn bên thứ ba thấy thì dùng “nhập sao kê”.";
    public static final String HELP_NO_PASSWORD = "🏦 Bot không bao giờ cần mật khẩu, mã PIN hay OTP ngân hàng. Ai hỏi những thứ đó đều là lừa đảo.";
    public static final String HELP_PRICE = "🏦 Bot không thu tiền. SePay có gói miễn phí với số giao dịch giới hạn mỗi tháng và các gói trả phí, bạn xem giá mới nhất ở sepay.vn.";
    public static final String HELP_READ_ONLY = "🏦 Không. Bot chỉ nhận tin báo, không có đường nào chuyển hay rút tiền.";
    public static final String HELP_UNKNOWN = "🏦 Nếu bạn không làm giao dịch này, hãy khóa thẻ hoặc tài khoản trong ứng dụng ngân hàng và gọi tổng đài in sau thẻ ngay. Bot không chặn giao dịch được.";
    public static final String NEVER_PASSWORD = "Đừng gửi mật khẩu hay mã OTP cho mình. Bạn xóa tin vừa rồi đi, và đổi mật khẩu nếu là mật khẩu thật.";
    public static final String ASK_DISCONNECT = "Ngắt nối %s? Khoản đã ghi vẫn giữ, bot ngừng nhận tin mới. Nhắn “đồng ý” để ngắt, “thôi” để giữ.";
    public static final String DISCONNECTED = "🏦 Đã ngắt. Bạn xóa webhook bên SePay nữa cho gọn.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String NOT_CONNECTED = "🏦 Bạn chưa nối ngân hàng nào.";
    public static final String STATUS = "🏦 Đang nối:%s";
    public static final String STATUS_LINE = "\n• %s, %s";
    public static final String LAST_EVENT = "tin gần nhất %s";
    public static final String NO_EVENT = "chưa có tin nào. Lâu quá không thấy thì xem lại webhook bên SePay";
    public static final String DIRECTION_OUT = "🏦 Được, chỉ báo tiền ra.";
    public static final String DIRECTION_IN = "🏦 Được, chỉ báo tiền vào.";
    public static final String MINIMUM = "🏦 Được, khoản dưới %s mình không báo.";
    public static final String QUIET = "🏦 Được, từ 22h tới 7h mình gom lại, sáng báo một lần.";
    public static final String NEVER_AUTO = "Mình không tự ghi, vì ngân hàng chỉ báo số tiền chứ không biết bạn mua gì. Bấm một nút là xong mỗi khoản.";
    public static final String CANCELLED = "Được. Bạn cứ nhắn “ăn trưa 50k” như trước, hoặc “nhập sao kê” cuối tháng.";

    // câu nhờ phần sổ nợ trả lời
    public static final String DEBT_QUERY = "%s còn nợ bao nhiêu";

    private BankFeedMessages() {
    }
}
