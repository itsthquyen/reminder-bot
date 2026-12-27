package vn.botnhacviec.teamfund.constants;

public final class FundMessages {
    public static final String APPROVAL = "Khoản này cần hai người duyệt. Dùng /plan chi quỹ|nội dung|số tiền.";

    public static final String CREATED = "💰 Đã lập %s, mỗi người %s%s. %s giữ tiền.\nAi chuyển xong nhắn “em chuyển rồi”, thủ quỹ nhắn “Lan đóng rồi” để xác nhận.";
    public static final String CREATED_OPENING = "💰 Đã lập %s, đang có %s. %s giữ tiền.";
    public static final String DUE = ", hạn %s";
    public static final String DUE_SET = "💰 Hạn đóng: %s. Mình nhắc trước %d ngày.";
    public static final String TREASURER = "💰 %s giữ tiền quỹ. Từ giờ %s xác nhận người đóng và ghi chi.";
    public static final String TREASURER_UNKNOWN = "Mình chưa gặp %s trong nhóm nên chưa giao được. Nhờ %s nhắn một câu có gọi bot rồi bạn nhắn lại.";
    public static final String EXEMPT = "💰 %s không phải đóng.";
    public static final String AMOUNT = "💰 Đã đổi mức đóng thành %s một người.";
    public static final String HALF = "💰 %s đóng %s.";
    public static final String MONTHLY = "💰 Được, đầu mỗi tháng mình mở kỳ thu mới.";
    public static final String REMIND_BEFORE = "💰 Được, mình nhắc trước hạn %d ngày.";
    public static final String RENAMED = "💰 Đã đổi tên thành %s.";
    public static final String EXTRA = "💰 Thu thêm %s một người, tổng mỗi người %s.";

    public static final String PAID = "✅ Đã nhận của %s: %s. Quỹ đang có %s.%s";
    public static final String PAID_ALL = "✅ Đã ghi mọi người đóng đủ, thêm %s. Quỹ đang có %s.";
    public static final String PAID_ALL_NOTE = " Mình chỉ tính %d người bot biết tên; còn ai nữa thì nhắn “Lan đóng rồi”.";
    public static final String WAITING = " Còn chờ: %s.";
    public static final String EVERYONE = " Mọi người mình biết đã đóng đủ.";
    public static final String CLAIMED = "🕐 %s báo đã chuyển %s. %s xem đã nhận chưa rồi nhắn “ok nhận được” hoặc “chưa thấy”.";
    public static final String CLAIM_REJECTED = "Được, mình bỏ lời báo của %s. %s xem lại giúp nhé.";
    public static final String NO_CLAIM = "Không có ai đang chờ xác nhận.";
    public static final String MOVED = "✅ Đã đổi: người đóng là %s, không phải %s. Quỹ đang có %s.";
    public static final String REFUNDED = "↩️ Đã trả lại %s %s. Quỹ còn %s.";
    public static final String NOTHING_TO_REFUND = "%s chưa ứng khoản nào. Muốn trả lại thì nhắn kèm số tiền, ví dụ “trả lại %s 50k”.";
    public static final String NOT_ENOUGH = "Quỹ chỉ còn %s, không đủ %s.";

    public static final String EXPENSE = "💸 Đã chi %s: %s. Quỹ còn %s.";
    public static final String EXPENSE_NEGATIVE = " Đang thiếu, bạn nhắn “thu thêm 50k” nếu cần.";
    public static final String EXPENSE_EDITED = "💸 Đã sửa khoản %s thành %s. Quỹ còn %s.";
    public static final String ASK_EXPENSE_DELETE = "Xóa khoản chi %s, %s? Lịch sử vẫn ghi lại việc xóa. Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String EXPENSE_DELETED = "Đã xóa khoản %s. Quỹ còn %s.";
    public static final String ADVANCED = "🙏 %s ứng %s: %s. Quỹ chưa trừ, khi trả thì nhắn “hoàn cho %s đi”.";
    public static final String NO_LABEL = "chi quỹ";

    public static final String UNPAID = "💰 Chưa đóng: %s.";
    public static final String UNPAID_NONE = "💰 Mọi người mình biết đã đóng đủ. Ai chưa từng nhắn với bot thì mình không thấy tên.";
    public static final String COLLECTED = "💰 Đã thu %s từ %d người.%s";
    public static final String BALANCE = "💰 %s còn %s.";
    public static final String EXPENSES = "💸 Đã chi %s:%s";
    public static final String EXPENSES_NONE = "💸 Quỹ chưa chi khoản nào.";
    public static final String LINE = "\n• %s · %s %s";
    public static final String REMIND = "💰 %s: %s chưa đóng %s%s.";
    public static final String REMINDED_TODAY = "Hôm nay mình nhắc rồi, mai nhắc tiếp để đỡ phiền mọi người.";
    public static final String SPLIT_REST = "💰 Quỹ dư %s, chia %d người đã đóng, mỗi người %s.%s Trả ai rồi thì nhắn “trả lại Lan %s”.";
    public static final String SPLIT_LEFT = " Lẻ %s để lại.";
    public static final String SPLIT_NONE = "💰 Quỹ không dư đồng nào để chia.";
    public static final String EXPORT = "💰 %s\nThu: %s\nChi: %s\nCòn: %s\n\nĐã đóng:%s%s";
    public static final String EXPORT_EXPENSES = "\n\nKhoản chi:%s";
    public static final String EXPORT_WAITING = "\n\nChưa đóng: %s";
    public static final String PERSON_LINE = "\n• %s: %s";
    public static final String HISTORY = "📜 Lịch sử %s:%s";
    public static final String HISTORY_LINE = "\n• %s %s";
    public static final String CLOSED = "🏁 Đã đóng %s. Thu %s, chi %s, còn %s.";
    public static final String ASK_CANCEL = "Hủy %s? Đã thu %s. Lịch sử vẫn giữ. Nhắn “đồng ý” để hủy, “thôi” để giữ.";
    public static final String CANCELLED = "Đã hủy %s.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String TREASURER_ONLY = "Việc này chỉ người giữ quỹ là %s ghi được.";
    public static final String ASK_LEFT = "%s rời nhóm thì tính sao: miễn đóng, hay trả lại phần đã đóng? Nhắn “%s miễn đóng” hoặc “trả lại %s 50k”.";
    public static final String QR_NEED_ACCOUNT = "Bạn chưa lưu số tài khoản nhận tiền. Nhắn riêng cho mình “lưu số tài khoản của mình để tạo mã QR” rồi quay lại đây.";
    public static final String QR_CAPTION = "💰 %s, %s một người.\nQuét mã rồi kiểm tra tên người nhận trước khi chuyển. Chuyển xong nhắn “em chuyển rồi”.";
    public static final String NEW_PERIOD = "💰 %s mở kỳ thu tháng %s, mỗi người %s%s.";

    // ---- lịch sử
    public static final String LOG_CREATED = "%s lập quỹ, mức %s";
    public static final String LOG_AMOUNT = "%s đổi mức đóng %s → %s";
    public static final String LOG_PAID = "%s xác nhận %s đóng %s";
    public static final String LOG_MOVED = "%s đổi người đóng %s → %s";
    public static final String LOG_EXPENSE = "%s ghi chi %s: %s";
    public static final String LOG_EXPENSE_EDIT = "%s sửa khoản %s: %s → %s";
    public static final String LOG_EXPENSE_DELETE = "%s xóa khoản %s, %s";
    public static final String LOG_REFUND = "%s trả lại %s %s";
    public static final String LOG_ADVANCE = "%s ghi %s ứng %s";
    public static final String LOG_TREASURER = "%s giao quỹ cho %s";
    public static final String LOG_EXEMPT = "%s miễn đóng cho %s";
    public static final String LOG_CLOSED = "%s đóng quỹ";
    public static final String LOG_CANCELLED = "%s hủy quỹ";

    private FundMessages() {
    }
}
