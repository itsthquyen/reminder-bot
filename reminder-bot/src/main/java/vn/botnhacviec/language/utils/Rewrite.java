package vn.botnhacviec.language.utils;

import java.util.regex.Pattern;

/**
 * Một lần thay chữ trong câu. Nhiều lần thay nối tiếp nhau thì liệt kê theo đúng thứ tự chạy,
 * thay cho kiểu gọi lồng nhau phải đọc ngược từ trong ra ngoài.
 *
 * @param once chỉ thay chỗ khớp đầu tiên
 */
public record Rewrite(Pattern pattern, String replacement, boolean once) {

    /** Thay mọi chỗ khớp. */
    public static Rewrite every(Pattern pattern, String replacement) {
        return new Rewrite(pattern, replacement, false);
    }

    /** Chỉ thay chỗ khớp đầu tiên. */
    public static Rewrite first(Pattern pattern, String replacement) {
        return new Rewrite(pattern, replacement, true);
    }

    /** Chạy lần lượt từng lần thay, từ trên xuống. */
    public static String apply(String text, Rewrite... rewrites) {
        String result = text;
        for (Rewrite rewrite : rewrites) {
            var matcher = rewrite.pattern.matcher(result);
            result = rewrite.once ? matcher.replaceFirst(rewrite.replacement) : matcher.replaceAll(rewrite.replacement);
        }
        return result;
    }
}
