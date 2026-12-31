package vn.botnhacviec.usualentry.constants;

/** Câu chữ của phần khoản quen. Chỗ %s được điền bằng formatted(). */
public final class UsualEntryMessages {

    public static final String LIST = "⚡ Các khoản bạn hay ghi. Bấm khoản nào là ghi cho hôm nay:";
    public static final String LIST_NONE = "⚡ Chưa có khoản nào lặp đủ 3 lần trong 30 ngày qua, cùng tên và cùng số tiền. Bạn cứ ghi như thường, đủ là mình tự làm nút.";
    public static final String LIST_DONE = "⚡ Hôm nay bạn đã ghi hết các khoản quen.";

    public static final String OF_DAY = "🔁 %s bạn ghi %d khoản. Bấm khoản nào là ghi cho hôm nay:";
    public static final String OF_DAY_MORE = "🔁 Còn các khoản này của %s. Bấm khoản nào là ghi cho hôm nay:";
    public static final String OF_DAY_NONE = "🔁 %s bạn chưa ghi khoản chi nào nên không có gì để ghi lại.";
    public static final String OF_DAY_DONE = "🔁 Hôm nay bạn đã ghi đủ các khoản như %s.";
    public static final String NOT_READABLE = "\nCòn %d khoản mình chưa ghi lại bằng nút được, bạn gõ giúp mình: %s.";
    public static final String YESTERDAY = "Hôm qua";
    public static final String YESTERDAY_LOWER = "hôm qua";
    public static final String ON_DAY = "Ngày %s";
    public static final String ON_DAY_LOWER = "ngày %s";
    public static final String GONE = "Khoản mẫu này không còn trong sổ nên mình chưa ghi gì. Bạn gõ giúp mình nhé.";

    public static final String NEW_BUTTON = "⚡ Bạn hay ghi “%s” nên mình để sẵn nút ở cuối khung chat, lần sau bấm là ghi. Không thích thì nhắn “tắt nút khoản quen”.";
    public static final String BETWEEN = "”, “";
    public static final String BUTTONS_ON = "⚡ Đã bật nút khoản quen ở cuối khung chat.";
    public static final String BUTTONS_ON_NONE = "⚡ Đã bật nút khoản quen. Hiện chưa có khoản nào lặp đủ 3 lần, có là mình thêm nút.";
    public static final String BUTTONS_OFF = "Đã bỏ nút khoản quen khỏi bàn phím. Muốn có lại thì nhắn “bật nút khoản quen”.";

    /** Cách viết gọn số tiền trên nút. */
    public static final String THOUSANDS = "%dk";
    public static final String MILLIONS = "%dtr";
    public static final String MILLIONS_AND = "%dtr%d";
    public static final String EXACT = "%dđ";
    public static final String SAY = "%s %s";
    public static final String SAY_SPEND = "chi %s";

    private UsualEntryMessages() {
    }
}
