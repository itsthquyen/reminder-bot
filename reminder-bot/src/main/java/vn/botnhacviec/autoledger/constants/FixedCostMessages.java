package vn.botnhacviec.autoledger.constants;

/** Câu chữ của khoản cố định hằng tháng. */
public final class FixedCostMessages {

    public static final String MADE = "📌 Từ giờ mình tự ghi “%s” %s vào %s hằng tháng, nhóm %s.\nLần đầu: %s. Tối hôm trước mình báo một câu để bạn kịp đổi.\n"
            + "Mình chỉ ghi sổ, không chuyển tiền thay bạn.";
    public static final String TODAY = "hôm nay";
    public static final String ON_DAY = "ngày %d";
    public static final String LAST_DAY = "ngày cuối tháng";
    public static final String REMIND_MADE = "🔔 Được, mình chỉ nhắc “%s” %s lúc 8:00 %s hằng tháng. Trả xong thì nhắn “đã đóng %s” để ghi vào sổ.";
    public static final String ASK = "📌 “%s” %s, %s hằng tháng.\nBạn muốn mình tự ghi vào sổ khi tới ngày, hay chỉ nhắc?";
    public static final String ASK_DAY = "📌 “%s” %s, tự ghi vào ngày mấy hằng tháng? Ví dụ “ngày 5” hoặc “cuối tháng”.";
    public static final String AUTO_BUTTON = "🤖 Tự ghi";
    public static final String REMIND_BUTTON = "🔔 Chỉ nhắc";
    public static final String DROPPED = "Được, mình chưa lưu gì.";
    public static final String EXPIRED = "Câu hỏi này đã cũ. Bạn nhắn lại khoản đó giúp mình.";
    public static final String INCOME = "Mình mới tự ghi được khoản phải trả. Tiền vào thì nối ngân hàng là mình tự nhận ra lương, hoặc nhắn “nhắc mình ghi lương ngày 5 hằng tháng”.";

    public static final String AHEAD = "📌 Mai mình tự ghi “%s” · %s vào sổ.\nTiền thì bạn vẫn tự trả nhé.";
    public static final String AHEAD_MANY = "📌 Mai mình tự ghi %d khoản cố định, tổng %s:%s\nTiền thì bạn vẫn tự trả nhé. Khoản nào tháng này khác thì bấm vào khoản đó.";
    public static final String AHEAD_LINE = "\n• %s · %s";
    public static final String FINE_BUTTON = "👍 Cứ ghi";
    public static final String ONCE_BUTTON = "✏️ Tháng này khác";
    public static final String SKIP_BUTTON = "⏭️ Bỏ qua kỳ này";
    public static final String FINE = "👌 Mai mình ghi.";

    public static final String LIST = "📌 Khoản cố định hằng tháng, tổng %s:";
    public static final String LIST_LINE = "\n• %s · %s · %s · %s%s";
    public static final String IS_AUTO = "tự ghi";
    public static final String IS_REMIND = "chỉ nhắc";
    public static final String IS_DONE = " · tháng này xong rồi";
    public static final String LIST_NONE = "📌 Bạn chưa có khoản cố định nào. Ví dụ “tiền nhà 3tr ngày 5 hằng tháng tự ghi”.";
    public static final String DETAIL = "📌 %s · %s · %s hằng tháng\n%s%s";
    public static final String DETAIL_AUTO = "Tới ngày mình tự ghi vào sổ.";
    public static final String DETAIL_REMIND = "Tới ngày mình chỉ nhắc, chưa tự ghi.";
    public static final String DETAIL_ONCE = "\nKỳ %s ghi %s.";
    public static final String AMOUNT_BUTTON = "✏️ Đổi số tiền";
    public static final String REMOVE_BUTTON = "🗑️ Xóa khoản này";
    public static final String BACK_BUTTON = "⬅️ Quay lại";

    public static final String ASK_ONCE = "Kỳ %s “%s” là bao nhiêu? Ví dụ “3tr2”. Các kỳ sau vẫn %s.";
    public static final String ASK_AMOUNT = "Từ giờ “%s” là bao nhiêu mỗi tháng? Đang là %s.";
    public static final String ONCE_SET = "✅ Kỳ %s mình ghi “%s” %s. Các kỳ sau vẫn %s.";
    public static final String AMOUNT_SET = "✅ Từ giờ “%s” là %s mỗi tháng.";
    public static final String SKIPPED = "Được, kỳ %s mình không ghi “%s”. Kỳ sau vẫn ghi như thường.";
    public static final String TURNED_OFF = "Được, “%s” không tự ghi nữa, tới ngày mình chỉ nhắc.";
    public static final String REMOVED = "Đã xóa khoản cố định “%s”. Các khoản đã ghi trong sổ vẫn còn.";
    public static final String NOT_FOUND = "Mình không thấy khoản cố định “%s”. Nhắn “khoản cố định” để xem các khoản đang có.";
    public static final String GONE = "Khoản cố định này không còn nữa.";
    public static final String PERIOD = "tháng %d";

    private FixedCostMessages() {
    }
}
