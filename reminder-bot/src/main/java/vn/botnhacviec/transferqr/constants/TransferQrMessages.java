package vn.botnhacviec.transferqr.constants;

public final class TransferQrMessages {

    public static final String ASK_PROFILE = "Bạn gửi giúp mình tên ngân hàng và số tài khoản nhận tiền, ví dụ “Vietcombank 0123456789”. Đừng gửi mật khẩu hay mã OTP.";
    public static final String ASK_ACCOUNT = "Số tài khoản %s của bạn là bao nhiêu?";
    public static final String ASK_BANK = "Số %s là của ngân hàng nào?";
    public static final String CONFIRM = "Tài khoản nhận tiền:\n%s · %s%s\nĐúng thì nhắn “đúng rồi”, sai thì nhắn lại phần sai.";
    public static final String NAME_PART = " · %s";
    public static final String SAVED = "✅ Đã lưu tài khoản %s · %s. Giờ chỉ cần nhắn “tạo mã QR 50k tiền ăn”.";
    public static final String CANCELLED = "Được, mình không lưu tài khoản nào.";
    public static final String SHOW = "Đang dùng: %s · %s%s. Nhắn “xóa tài khoản đã lưu” để bỏ.";
    public static final String SHOW_NONE = "Chưa lưu tài khoản nào. " + ASK_PROFILE;
    public static final String ASK_REPLACE = "Đang lưu %s · %s. Đổi sang %s · %s nhé? Nhắn “đồng ý” để đổi, “thôi” để giữ.";
    public static final String ASK_REMOVE = "Xóa tài khoản %s · %s đã lưu? Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String REMOVED = "Đã xóa tài khoản nhận tiền.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String NO_SECRET = "Đừng gửi mật khẩu, mã PIN hay OTP cho bot hay bất kỳ ai. Tạo mã nhận tiền chỉ cần tên ngân hàng và số tài khoản. Bạn nên xóa tin vừa gửi.";
    public static final String HELP_PRIVACY = "Bot chỉ lưu tên ngân hàng và số tài khoản, có mã hóa, để tạo mã nhận tiền. Số tài khoản không đủ để lấy tiền của bạn. Xóa lúc nào cũng được bằng “xóa tài khoản đã lưu”.";
    public static final String HELP_NO_TRANSFER = "Không. Bot chỉ tạo mã để người khác chuyển cho bạn, không đăng nhập ngân hàng và không chuyển tiền được.";
    public static final String HELP_MULTIPLE = "Hiện bot nhớ một tài khoản. Muốn dùng tài khoản khác cho một mã, nhắn “đổi sang” kèm ngân hàng và số tài khoản.";

    public static final String CAPTION = "Mã nhận tiền%s%s\n%s · %s%s";
    public static final String CAPTION_AMOUNT = " %s";
    public static final String CAPTION_NOTE = " · nội dung “%s”";
    public static final String CAPTION_FROM = " · từ %s";
    public static final String CAPTION_CHECK = "\nBạn quét thử, xem đúng tên người nhận rồi hãy gửi cho người khác.";
    public static final String POLITE = "\n\nLời nhắn gửi kèm: “%s ơi, mình gửi mã chuyển khoản%s nhé. Khi nào tiện thì chuyển giúp mình, cảm ơn nhiều!”";
    public static final String POLITE_YOU = "Bạn";
    public static final String DRAFT = "Đã ghi mã%s%s.";
    public static final String SPLIT = "\nChia %d người, mỗi người %s.";
    public static final String NOTHING_TO_SHOW = "Chưa có mã nào vừa tạo. Ví dụ “tạo mã QR 50k tiền ăn”.";
    public static final String CANNOT_SEE_BANK = "Bot không xem được tài khoản ngân hàng nên không biết tiền đã về chưa. Bạn kiểm tra trong ứng dụng ngân hàng nhé.";
    public static final String ASK_RECORD = "Ghi thu %s vào sổ không? Nhắn “ghi thu đi” để ghi, “thôi” để bỏ qua.";
    public static final String ASK_RECORD_ANY = "Bạn nhận được bao nhiêu để mình ghi thu?";
    public static final String INCOME_COMMAND = "+%d %s";
    public static final String INCOME_DEFAULT = "chuyển khoản";
    public static final String PAID_COMMAND = "%s trả mình %d đồng";
    public static final String HELP_PRINT = "In được. Tải ảnh mã về rồi in, khổ từ 3 cm trở lên là quét tốt. Mã không có số tiền thì dùng được nhiều lần.";
    public static final String HELP_SCAN = "Bạn thử tăng độ sáng màn hình, để mã nằm trọn trong khung quét. Vẫn không được thì gửi số tài khoản: %s.";
    public static final String NO_DEBT = "Mình không thấy ai đang nợ bạn trong sổ nợ. Ví dụ “Nam nợ mình 200k”.";
    public static final String NO_DEBT_OF = "Mình không thấy %s nợ bạn khoản nào.";
    public static final String ALL_DEBTS = "Đang nợ bạn:%s\nBấm tên để lấy mã của từng người.";
    public static final String DEBT_LINE = "\n• %s · %s";
    public static final String DEBT_NOTE = "tra tien";
    public static final String CHANGED_MIND = "Được, mình bỏ mã này.";

    private TransferQrMessages() {
    }
}
