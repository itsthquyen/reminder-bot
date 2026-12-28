package vn.botnhacviec.bankstatement.constants;

public final class StatementMessages {

    public static final String START = "📄 Bạn gửi tệp sao kê .xlsx hoặc .csv vào đây, tối đa %d dòng. Mình đọc xong sẽ cho xem trước, bạn đồng ý mới ghi.%s";
    public static final String START_BANK = "\n%s: vào phần lịch sử giao dịch hoặc sao kê trên trang web ngân hàng, chọn xuất Excel.";
    public static final String FROM_SAVED = "📄 Được, khi có tệp mình chỉ lấy giao dịch từ ngày %s.";
    public static final String NEED_EXCEL = "Mình đọc được sao kê dạng .xlsx và .csv thôi, bản PDF thì chưa. Trên trang web ngân hàng thường có nút xuất Excel.";
    public static final String OLD_EXCEL = "Tệp này là Excel đời cũ (.xls) hoặc đang có mật khẩu. Bạn mở bằng Excel, bỏ mật khẩu rồi lưu lại thành .xlsx giúp mình.";
    public static final String NOT_STATEMENT = "Đây không phải tệp sao kê. Bạn gửi tệp .xlsx hoặc .csv xuất từ ngân hàng nhé.";
    public static final String TOO_BIG = "Tệp lớn quá, mình nhận tối đa 5 MB. Bạn chọn khoảng ngày ngắn hơn rồi xuất lại.";
    public static final String BROKEN = "Mình không mở được tệp này. Bạn thử xuất lại từ trang ngân hàng.";
    public static final String NO_COLUMNS = "Mình chưa nhận ra các cột trong tệp.%s\nBạn cho mình biết, ví dụ “cột ngày A, nội dung C, tiền ra D, tiền vào E”, rồi gửi lại tệp.";
    public static final String TITLES_SEEN = " Tiêu đề mình thấy: %s.";
    public static final String NO_ROWS = "Tệp có tiêu đề nhưng không có dòng giao dịch nào.";
    public static final String LAYOUT_SAVED = "📄 Đã nhớ các cột. Bạn gửi lại tệp giúp mình.";
    public static final String FILE_KNOWN = "📄 Tệp này đã nhập ngày %s rồi nên mình không ghi lần nữa.";
    public static final String FILE_WAITING = "📄 Tệp này đang chờ bạn duyệt.\n\n%s";

    public static final String PREVIEW = "📄 Sao kê %s → %s, %d dòng.\nTiền ra %s (%d dòng), tiền vào %s (%d dòng).%s\n%s%s";
    public static final String PREVIEW_DUPLICATE = "\n• %d dòng có thể đã ghi rồi, mình bỏ qua";
    public static final String PREVIEW_OWN = "\n• %d dòng chuyển nội bộ, rút tiền, không tính là chi";
    public static final String PREVIEW_EXCLUDED = "\n• %d dòng đã bỏ";
    public static final String PREVIEW_UNKNOWN = "\n• %d dòng chưa rõ nhóm";
    public static final String ROW = "\n%d. %s · %s%s · %s · %s";
    public static final String ROW_MORE = "\n… và %d dòng nữa.";
    public static final String NEXT = "\n\nNhắn “ghi đi” để ghi, “dòng 3 là ăn uống” để đổi nhóm, “bỏ dòng 5”, hoặc “hủy”.";
    public static final String UNKNOWN_CATEGORY = "chưa rõ nhóm";
    public static final String OWN = "chuyển nội bộ";
    public static final String REFUND = "hoàn tiền";
    public static final String DEBT = "trả nợ";
    public static final String OUT = "−";
    public static final String IN = "+";

    public static final String COMMITTED = "✅ Đã ghi %d khoản: chi %s, thu %s.%s Muốn bỏ hết lần nhập này thì nhắn “hoàn tác”.";
    public static final String COMMITTED_SKIPPED = " Bỏ qua %d dòng.";
    public static final String COMMITTED_LEFT = " Còn %d dòng chưa rõ nhóm đang chờ bạn.";
    public static final String NOTHING_LEFT = "Không còn dòng nào để ghi.";
    public static final String CANCELLED = "Đã hủy, chưa ghi khoản nào.";
    public static final String KEPT_DRAFT = "Được, mình giữ bản nháp. Khi nào xem tiếp, nhắn “duyệt sao kê”.";
    public static final String ASK_UNDO = "Bỏ cả %d khoản vừa nhập từ sao kê? Khoản bạn ghi tay vẫn giữ. Nhắn “đồng ý” để bỏ, “thôi” để giữ.";
    public static final String UNDONE = "Đã bỏ %d khoản của lần nhập đó.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String NO_DRAFT = "Chưa có sao kê nào đang duyệt. Bạn gửi tệp .xlsx hoặc .csv vào đây nhé.";

    public static final String RULE = "📄 %s → %s, %d dòng.%s";
    public static final String RULE_KEPT = " Từ giờ mình tự xếp như vậy.";
    public static final String RULE_SPENDING = " Đã đổi cả các khoản vừa ghi.";
    public static final String ROW_SET = "📄 Dòng %d → %s.";
    public static final String ROW_NONE = "Bản nháp không có dòng %s.";
    public static final String EXCLUDED = "📄 Đã bỏ %d dòng, còn %d dòng sẽ ghi.";
    public static final String MARKED = "📄 Đã đánh dấu %d dòng %s %s là ghi tay rồi, mình bỏ qua.";
    public static final String MARKED_NONE = "Không thấy dòng nào của %s số tiền %s.";
    public static final String DEBT_SET = "📄 Đã đánh dấu %d dòng của %s là trả nợ. Lúc ghi mình trừ vào sổ nợ, không tính là chi.";
    public static final String REFUND_SET = "📄 %d dòng hoàn tiền sẽ trừ vào khoản đã mua, không tính là thu nhập.";
    public static final String CATEGORY_UNKNOWN = "Mình không có nhóm “%s”. Các nhóm: %s.";
    public static final String COUNT_DUPLICATES = "📄 Có %d dòng có thể trùng.%s";
    public static final String TOTAL_OUT = "📄 Tổng tiền ra trong tệp: %s, trong đó tính là chi %s.";
    public static final String UNKNOWN_ROWS = "📄 %d dòng chưa rõ nhóm:%s";
    public static final String UNKNOWN_NONE = "📄 Dòng nào cũng có nhóm rồi.";
    public static final String COUNT = "📄 Lần nhập gần nhất ghi %d khoản.";
    public static final String LAST_DATE = "📄 Lần trước nhập tới ngày %s.";
    public static final String LAST_NONE = "📄 Bạn chưa nhập sao kê lần nào.";
    public static final String FILE_DELETED = "📄 Bot không giữ tệp gốc, đọc xong là bỏ. Trong máy chủ chỉ còn các dòng giao dịch đã mã hóa.";
    public static final String ASK_OWNER = "Khoản đó là %s trả hộ hay mua cho %s? Nếu là nợ thì nhắn “%s nợ tôi …” hoặc “tôi nợ %s …”.";

    public static final String HELP = "📄 Sao kê là bảng liệt kê mọi giao dịch của tài khoản trong một khoảng ngày. Gửi tệp Excel của nó vào đây, mình ghi giúp thay vì bạn gõ từng khoản.";
    public static final String HELP_DOWNLOAD = "📄 Vào trang web%s bằng máy tính, mở lịch sử giao dịch hoặc sao kê tài khoản, chọn khoảng ngày rồi bấm xuất Excel. Ứng dụng điện thoại thường chỉ xuất PDF. Tên nút mỗi ngân hàng mỗi khác, mình không chắc chỗ chính xác.";
    public static final String HELP_PASSWORD = "📄 Bạn mở tệp bằng Excel với mật khẩu ngân hàng gửi, vào Tệp → Thông tin → Bảo vệ sổ làm việc để bỏ mật khẩu rồi lưu lại. Đừng nhắn mật khẩu cho mình.";
    public static final String HELP_PRIVACY = "📄 Tệp được đọc ngay trên máy chủ của bot rồi bỏ, không gửi cho bên nào khác, không dùng AI. Nội dung từng dòng được mã hóa. Muốn xóa sạch thì hủy bản nháp hoặc hoàn tác.";
    public static final String HELP_COLUMNS = "📄 Tiền ra là cột “Ghi nợ” hay “Debit”, tiền vào là “Ghi có” hay “Credit”. Nếu mình đọc ngược, nhắn “cột tiền ra D, tiền vào E”.";
    public static final String HELP_WEB = "📄 Duyệt sao kê hiện làm trong chat. Sau khi ghi, bạn xem và sửa từng khoản ở mục Thu chi trên web.";

    /** Nhóm chi của “hóa đơn”. */
    public static final String LIVING = "Sinh hoạt";

    public static final String ANY_BANK = " ngân hàng";

    private StatementMessages() {
    }
}
