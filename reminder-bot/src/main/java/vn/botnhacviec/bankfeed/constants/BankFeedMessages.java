package vn.botnhacviec.bankfeed.constants;

public final class BankFeedMessages {

    public static final String EVENT_OUT = "🏦 %s vừa trừ %s\n%s\nGhi vào %s nhé?";
    public static final String EVENT_IN = "🏦 %s vừa nhận %s\n%s\nĐây là tiền gì? Ví dụ “tiền lương”, “nó trả nợ đó”, hoặc “bỏ qua”.";
    public static final String SOME_BANK = "Ngân hàng";
    public static final String PLAIN_LABEL = "Giao dịch %s";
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

    public static final String DISABLED = "🏦 Phần tự nhận giao dịch đang tắt, chủ bot chưa bật. Trong lúc chờ, bạn nhập sao kê được: nhắn “nhập sao kê”.";
    public static final String CHOOSE = "🏦 Nối %s để bot tự biết mỗi khi có giao dịch. Bạn đang dùng điện thoại nào?\n"
            + "Điện thoại sẽ tự chuyển tin báo của ngân hàng tới bot. Miễn phí, không qua bên thứ ba, cài một lần khoảng 5 phút.";
    public static final String CHOOSE_ANY = "ngân hàng";
    public static final String CHOOSE_SEPAY = "\nHoặc nối qua SePay: họ đọc tài khoản rồi báo cho bot.";
    public static final String ANDROID_BUTTON = "🤖 Android";
    public static final String IPHONE_BUTTON = "🍎 iPhone";
    public static final String SEPAY_BUTTON = "🔌 Qua SePay";
    public static final String COPY_BUTTON = "📋 Chép địa chỉ";
    public static final String AUTO_ON_BUTTON = "✅ Bật tự ghi";
    public static final String AUTO_OFF_BUTTON = "Vẫn hỏi từng khoản";
    public static final String NEW_ADDRESS_BUTTON = "🔑 Tạo địa chỉ mới";
    public static final String PHONE = "Điện thoại";
    /** Khi đã gửi được tệp cài sẵn vào khung chat. */
    public static final String ANDROID_FILE = "🤖 Nối điện thoại Android\n\n"
            + "1. Cài ứng dụng MacroDroid từ CH Play, mở lên một lần và cho phép đọc thông báo khi được hỏi.\n"
            + "2. Bấm vào tệp bot-tin-ngan-hang.macro mình vừa gửi, chọn mở bằng MacroDroid. Điện thoại không hỏi thì mở MacroDroid → Export/Import → Import, "
            + "rồi chọn tệp đó trong thư mục tải về.\n"
            + "3. Lưu macro, rồi bấm chạy thử.\n\n"
            + "Tệp có sẵn địa chỉ riêng của bạn và 18 ngân hàng phổ biến. Ngân hàng của bạn chưa có thì mở macro, bấm vào phần Trigger để thêm. "
            + "Không mở được tệp thì bấm “Cài từng bước”.";
    public static final String MACRO_CAPTION = "📎 Mở tệp này bằng MacroDroid. Trong tệp có địa chỉ riêng của bạn, đừng chuyển cho người khác.";
    public static final String MACRO_NOT_SENT = "Chưa gửi được tệp vào khung chat Telegram. Bạn cài theo từng bước ở trang này, hoặc tạo lại địa chỉ rồi thử lại.";
    public static final String STEPS_BUTTON = "📱 Cài từng bước";
    public static final String FILE_SECRET = "\n\n🔑 Tệp này là bí mật: ai có nó thì gửi được giao dịch giả vào sổ của bạn. "
            + "Lỡ lộ thì nhắn “đổi địa chỉ điện thoại”.\nCài xong, tin đầu tiên tới là mình báo ngay.";
    public static final String ANDROID = "🤖 Nối điện thoại Android\n\n"
            + "1. Cài ứng dụng MacroDroid từ CH Play rồi mở lên, cho phép đọc thông báo khi được hỏi.\n"
            + "2. Thêm macro. Phần Trigger (kích hoạt) chọn Notification → Notification Received → chọn đúng ứng dụng ngân hàng → Any text.\n"
            + "3. Phần Action (hành động) chọn HTTP Request, kiểu POST, dán địa chỉ này vào ô URL:\n%s\n"
            + "4. Vẫn trong HTTP Request, mở Content Body, kiểu text/plain, điền đúng dòng này:\n{not_app_name} {not_title} {notification}\n"
            + "5. Đặt tên macro, lưu lại, rồi bấm chạy thử macro.";
    public static final String IPHONE = "🍎 Nối iPhone (cần iOS 27, từ iPhone 11 trở lên)\n\n"
            + "1. Mở ứng dụng Phím tắt → Tự động hóa → dấu + → Thông báo → chọn ứng dụng ngân hàng, để trống phần lọc, chọn chạy ngay.\n"
            + "2. Thêm tác vụ “Lấy nội dung của URL”, dán địa chỉ này:\n%s\n"
            + "3. Bấm mũi tên cạnh tác vụ: phương thức POST, nội dung yêu cầu JSON, thêm trường văn bản tên là text, giá trị chọn biến Thông báo.\n"
            + "4. Bấm Xong. Trong Cài đặt → Thông báo, ứng dụng ngân hàng phải để hiện bản xem trước.\n\n"
            + "iOS cũ hơn: ở bước 1 chọn Tin nhắn thay cho Thông báo, dùng được khi ngân hàng gửi SMS.";
    public static final String PHONE_SECRET = "\n\n🔑 Địa chỉ trên là bí mật và chỉ hiện một lần: ai có nó thì gửi được giao dịch giả vào sổ của bạn. "
            + "Lỡ lộ thì nhắn “đổi địa chỉ điện thoại”.\nCài xong, tin đầu tiên tới là mình báo ngay.";
    public static final String PHONE_WORKS = "✅ Đã nối được với điện thoại của bạn.%s";
    public static final String WORKS_AUTO = "\nTừ giờ mình tự ghi các giao dịch, tối gửi một bảng để bạn xem lại.";
    public static final String WORKS_ASK = "\nMỗi giao dịch mình sẽ hỏi trước khi ghi. Muốn mình ghi luôn, tối gửi một bảng để xem lại, thì bật tự ghi.";
    public static final String UNREAD = "🏦 Điện thoại vừa chuyển một tin ngân hàng mà mình không đọc ra số tiền, nên chưa ghi gì. "
            + "Bạn dán tin đó vào đây, che bớt số tài khoản, để mình thử đọc lại.";
    public static final String ADDRESS_REVOKED = "🔑 Địa chỉ cũ đã ngừng dùng được. Bạn đang dùng điện thoại nào?";

    public static final String AUTO_ASK = "🤖 Tự ghi nghĩa là: tiền ra là mình ghi luôn vào sổ và đoán nhóm, tiền vào chỉ tự ghi khi rõ là lương hoặc hoàn tiền, "
            + "chưa rõ vẫn hỏi. Chuyển giữa hai tài khoản của bạn thì không tính là chi.\nCứ 21:00 mình gửi một bảng để bạn sửa nhóm hoặc bỏ khoản sai.";
    public static final String AUTO_IS_ON = "✅ Đã bật tự ghi giao dịch ngân hàng. 21:00 mỗi tối mình gửi một bảng để bạn xem lại. Tắt bằng “tắt tự ghi”.%s";
    /** Câu lệnh tương đương với nút bật tự ghi. */
    public static final String AUTO_COMMAND = "bật tự ghi";
    public static final String AUTO_IS_OFF = "Được, từ giờ mỗi giao dịch ngân hàng mình hỏi trước khi ghi.";
    public static final String AUTO_NOT_CONNECTED = "\nBạn chưa nối ngân hàng nào, nên giờ chưa có gì để ghi. Bạn đang dùng điện thoại nào?";
    public static final String NOT_CONNECTED_YET = "\nBạn chưa nối xong ngân hàng nào. Nối rồi thì nhắn lại câu này giúp mình.";
    public static final String NOTICE_WHEN = "bảng xem lại lúc 21:00";
    public static final String NOTICE_NOT_CONNECTED = "chưa nối, nhắn “nối điện thoại”";
    public static final String MOVED_NOTE = "\n\n🔁 Không tính là chi: %s.";
    public static final String MOVED_PART = "%s %s";
    public static final String MOVED_CASH = "rút tiền mặt";
    public static final String MOVED_SAVING = "tiền tiết kiệm";
    public static final String MOVED_WALLET = "nạp ví";
    public static final String MOVED_OWN = "chuyển giữa hai tài khoản của bạn";
    public static final String CONNECT = "🏦 Để nối %s, bạn tự đăng ký ở sepay.vn, thêm tài khoản, rồi tạo webhook kiểu HMAC-SHA256 với:\n• Địa chỉ: %s\n• Khóa bí mật: %s\n\nHai dòng này chỉ hiện một lần, đừng đưa cho ai. Mỗi giao dịch mình hỏi bạn trước khi ghi. Loại “chỉ tiền ra” hiện SePay chỉ hỗ trợ vài ngân hàng, bạn xem trang của họ.";
    public static final String HELP_PRIVACY = "🏦 Nối bằng điện thoại thì tin đi thẳng từ máy bạn tới bot, không qua bên thứ ba. Bot chỉ lưu số tiền, nội dung và mấy số cuối tài khoản, dạng mã hóa; tin có mã OTP thì bỏ ngay. Nối qua SePay thì SePay cũng thấy biến động của tài khoản đó.";
    public static final String HELP_NO_PASSWORD = "🏦 Bot không bao giờ cần mật khẩu, mã PIN hay OTP ngân hàng. Ai hỏi những thứ đó đều là lừa đảo.";
    public static final String HELP_PRICE = "🏦 Bot không thu tiền, nối bằng điện thoại cũng miễn phí. SePay có gói miễn phí giới hạn số giao dịch mỗi tháng và các gói trả phí, bạn xem giá mới nhất ở sepay.vn.";
    public static final String HELP_READ_ONLY = "🏦 Không. Bot chỉ nhận tin báo, không có đường nào chuyển hay rút tiền.";
    public static final String HELP_UNKNOWN = "🏦 Nếu bạn không làm giao dịch này, hãy khóa thẻ hoặc tài khoản trong ứng dụng ngân hàng và gọi tổng đài in sau thẻ ngay. Bot không chặn giao dịch được.";
    public static final String NEVER_PASSWORD = "Đừng gửi mật khẩu hay mã OTP cho mình. Bạn xóa tin vừa rồi đi, và đổi mật khẩu nếu là mật khẩu thật.";
    public static final String ASK_DISCONNECT = "Ngắt nối %s? Khoản đã ghi vẫn giữ, bot ngừng nhận tin mới. Nhắn “đồng ý” để ngắt, “thôi” để giữ.";
    public static final String DISCONNECTED = "🏦 Đã ngắt, địa chỉ cũ không dùng được nữa. Bạn tắt macro, phím tắt hoặc webhook đã cài cho gọn.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String NOT_CONNECTED = "🏦 Bạn chưa nối ngân hàng nào.";
    public static final String STATUS = "🏦 Đang nối:%s";
    public static final String STATUS_LINE = "\n• %s, %s";
    public static final String LAST_EVENT = "tin gần nhất %s";
    public static final String PHONE_NO_EVENT = "chưa có tin nào. Mở lại macro hoặc phím tắt trên điện thoại rồi bấm chạy thử";
    public static final String STATUS_AUTO = "\nTự ghi: %s";
    public static final String IS_ON = "đang bật";
    public static final String IS_OFF = "đang tắt, mỗi khoản đều hỏi";
    public static final String NO_EVENT = "chưa có tin nào. Lâu quá không thấy thì xem lại webhook bên SePay";
    public static final String DIRECTION_OUT = "🏦 Được, chỉ báo tiền ra.";
    public static final String DIRECTION_IN = "🏦 Được, chỉ báo tiền vào.";
    public static final String MINIMUM = "🏦 Được, khoản dưới %s mình không báo.";
    public static final String QUIET = "🏦 Được, từ 22h tới 7h mình gom lại, sáng báo một lần.";
    public static final String CANCELLED = "Được. Bạn cứ nhắn “ăn trưa 50k” như trước, hoặc “nhập sao kê” cuối tháng.";

    // câu nhờ phần sổ nợ trả lời
    public static final String DEBT_QUERY = "%s còn nợ bao nhiêu";

    private BankFeedMessages() {
    }
}
