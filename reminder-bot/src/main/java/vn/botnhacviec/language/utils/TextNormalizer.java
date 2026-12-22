package vn.botnhacviec.language.utils;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Chuẩn hóa chuỗi tiếng Việt.
 * <p>
 * Quan trọng: {@link #fold(String)} bỏ dấu theo kiểu <b>1 ký tự → 1 ký tự</b>, nên vị trí (index)
 * trong chuỗi đã bỏ dấu khớp với vị trí trong chuỗi gốc. Nhờ vậy parser có thể dò mẫu trên chuỗi
 * không dấu nhưng vẫn cắt nội dung từ chuỗi gốc có dấu.
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    /** Đưa về dạng Unicode dựng sẵn (NFC) — gõ "tổ hợp" hay "dựng sẵn" đều như nhau. */
    public static String nfc(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC);
    }

    public static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    /** Bỏ dấu tiếng Việt, giữ nguyên độ dài chuỗi. Đầu vào nên là NFC. */
    public static String fold(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == 'đ') {
                sb.append('d');
            } else if (c == 'Đ') {
                sb.append('D');
            } else if (c < 128) {
                sb.append(c);
            } else {
                String d = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
                sb.append(d.charAt(0));
            }
        }
        return sb.toString();
    }
}
