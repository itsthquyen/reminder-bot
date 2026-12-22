package vn.botnhacviec.language.utils;

import java.util.regex.Pattern;

/** Các biến thể dùng để nhận diện ý định và tìm kiếm. Không ghi đè nội dung người dùng. */
public final class ChatLanguage {
    private ChatLanguage() {}

    public static String fold(String text) {
        return TextNormalizer.fold(TextNormalizer.lower(TextNormalizer.nfc(text))).strip();
    }

    private static final Pattern PASSWORD = Pattern.compile("\\b(?:mat\\s*khau|mk|pass(?:word)?|pwd)\\b");

    public static String terms(String text) {
        return PASSWORD.matcher(fold(text)).replaceAll("pass")
                .replaceAll("\\b(?:wi[ -]?fi|wf)\\b", "wifi")
                .replaceAll("\\b(?:so dien thoai|sdt|sddt|so dt|dien thoai|dt)\\b", "sdt")
                .replaceAll("\\b(?:so tai khoan|so tk|stk)\\b", "stk")
                .replaceAll("\\b(?:tai khoan|tk)\\b", "taikhoan")
                .replaceAll("\\b(?:dia chi|dchi|d/c)\\b|^dc\\b", "diachi")
                .replaceAll("\\b(?:sinh nhat|snhat|sn)\\b", "sinhnhat")
                .replaceAll("\\b(?:bien so xe|bien so|bsx)\\b", "bienso")
                .replaceAll("\\b(?:email|e-mail|mail)\\b", "email")
                .replaceAll("\\b(?:can cuoc cong dan|can cuoc|cccd)\\b", "cccd")
                .replaceAll("\\b(?:bn|bnh|bnhiu|bao nhiu)\\b", "bao nhieu")
                .replaceAll("\\b(?:ko|kh|khong|hok|hong|khum|hem|khg|k0|k)\\b", "khong")
                .replaceAll("\\b(?:ntn|nhu nao)\\b", "the nao")
                .replaceAll("\\b(?:mssv|ma sinh vien)\\b", "mssv")
                .replaceAll("\\b(?:mst|ma so thue)\\b", "mst")
                .replaceAll("\\s+", " ");
    }

    private static final Pattern CASUAL_NO=Pattern.compile("(?iuU)\\b(?:hok|hông|hong|hổng|khum|hem|hôngg|khong|không|ko|k0|khg|chưa|chua|chẳng)\\b");
    private static final Pattern PRIVATE=Pattern.compile("\\b(?:ma pin|pin|ma otp|otp|stk|so tai khoan|cccd|can cuoc|ma xac nhan|ma xac thuc)\\b|(?<!\\d)(?:\\d[ .-]?){9,19}(?!\\d)");

    // Tên hàng có chữ trông như phủ định ("chân không") hoặc bỏ dấu thì trùng lệnh ("sữa" → "sua").
    private static final Pattern PRODUCT=Pattern.compile(
            "(?iuU)\\b(?:chân không|hut chan khong|không (?:dây|đường|cồn|độ|khí)|sữa|lựu|tím|nhạc|váy)\\b");

    /** Che tên hàng trước khi dò từ khóa. Chỉ dùng để phân loại, không dùng làm nội dung lưu. */
    public static String maskProducts(String text) {
        return PRODUCT.matcher(TextNormalizer.nfc(text)).replaceAll("hàng");
    }

    public static boolean negative(String text) {
        return CASUAL_NO.matcher(maskProducts(text)).find();
    }

    public static boolean sensitive(String text) {
        return text!=null && (password(text) || PRIVATE.matcher(fold(text)).find());
    }

    public static boolean password(String text) {
        return PASSWORD.matcher(fold(text)).find();
    }

    /** Chỉ mở rộng từ viết tắt trong câu đặt lịch, không đụng vào giá trị ghi chú. */
    public static String reminder(String text) {
        return text.replaceFirst("(?iu)^(?:đặt lịch|dat lich|hẹn giờ|hen gio|tạo nhắc|tao nhac|remind)\\s+", "")
                .replaceAll("(?iuU)\\b(?:hnay|h\\.nay|homnay)\\b", "hôm nay")
                .replaceAll("(?iuU)\\b(?:ngmai|ngaymai|ng mai|nmai)\\b", "mai")
                .replaceAll("(?iuU)\\b(?:smai|s mai)\\b", "sáng mai")
                .replaceAll("(?iuU)\\b(?:cmai|ch mai)\\b", "chiều mai")
                .replaceAll("(?iuU)\\b(?:tnay|t nay|toinay)\\b", "tối nay")
                .replaceAll("(?iuU)\\b(?:cnay|ch nay|chieunay)\\b", "chiều nay")
                .replaceAll("(?iuU)\\b(?:hngay|hangngay)\\b", "hàng ngày")
                .replaceAll("(?iuU)\\b(\\d{1,3})\\s*['’]\\s*(?:nua|nữa|nx)\\b", "$1 phút nữa")
                .replaceAll("(?iuU)\\b(\\d{1,3})\\s*(?:ph|phut|p|mins?)\\s*(?:nua|nữa|nx)\\b", "$1 phút nữa")
                .replaceAll("(?iuU)\\b(\\d{1,2})\\s*(?:h|g|tieng|tiếng)\\s*(?:nx|nua|nữa)\\b", "$1 tiếng nữa")
                .replaceAll("(?iuU)\\b(\\d{1,2})[hg]r\\b", "$1 giờ rưỡi")
                .replaceAll("(?iuU)\\b(\\d{1,2})[hg]([0-5]\\d)p\\b", "$1h$2")
                .replaceAll("(?iu)^(?:nhac|nhắc|remind)\\s+(?:t|m|mk|tớ|to|tui|mình|mình ơi)\\s+", "nhắc ")
                .replaceAll("(?iuU)\\bbtvn\\b", "bài tập về nhà")
                .replaceAll("(?iu)(\\b(?:làm|lam|nộp|nop)\\s+)bt\\b", "$1bài tập");
    }
}
