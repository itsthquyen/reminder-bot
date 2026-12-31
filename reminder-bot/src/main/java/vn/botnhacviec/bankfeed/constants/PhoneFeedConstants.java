package vn.botnhacviec.bankfeed.constants;

import java.util.List;
import java.util.regex.Pattern;

/** Tên trường và cách viết trong gói tin điện thoại gửi tới. */
public final class PhoneFeedConstants {

    public static final String FORM = "x-www-form-urlencoded";
    public static final List<String> AMOUNT_FIELDS = List.of("amount", "so_tien", "sotien");
    public static final List<String> MERCHANT_FIELDS = List.of("merchant", "noi", "name", "ten");
    /** Dòng đầu của tin do tệp macro cài sẵn gửi: tên ứng dụng, tiêu đề, phần chữ ngắn, rồi tới phần chữ mở rộng. */
    public static final String MACRO_MARK = "bnv1";
    public static final String EXPANDED_MARK = "[[[";
    /** Chỗ điền mà MacroDroid không thay được, ví dụ khi bấm chạy thử. */
    public static final Pattern UNFILLED = Pattern.compile("[{\\[]not(?:_\\w+|ification)[}\\]]");
    /** Tin gửi thử lúc cài đặt. */
    public static final Pattern TEST = Pattern.compile("^(?:thu|test|kiem tra|ping|hello|xin chao)\\b.{0,40}$");
    /** Tiền Việt từ iPhone: “52.000 ₫”, “₫52,000”, “52000”. Có dấu tiền khác thì không đọc. */
    public static final Pattern VND = Pattern.compile("^(?:₫|đ|vnd)? ?(\\d{1,3}(?:[.,]\\d{3})+|\\d{4,})(?:[.,]00?)? ?(?:₫|đ|vnd|vnđ)?$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    public static final Pattern SPACES = Pattern.compile("[\\s\\u00A0\\u202F]+");

    private PhoneFeedConstants() {
    }
}
