package vn.botnhacviec.language.constants;

import java.util.List;
import java.util.regex.Pattern;

/** Cách miền Trung, miền Nam nói về thời gian, đổi về dạng mà mọi bộ đọc đều hiểu. */
public final class RegionalTimeWords {

    /** Nội dung người dùng nhờ ghi thì giữ nguyên từng chữ. */
    public static final Pattern KEEP_AS_IS = Pattern.compile("^\\s*(?:ghi|lưu|note|nhật ký|luu|nhat ky)(?![\\p{L}]).*", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);

    public record Word(Pattern said, String standard) {
        private static Word of(String said, String standard) {
            return new Word(Pattern.compile("(?<![\\p{L}\\d])(?:" + said + ")(?![\\p{L}\\d])", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE), standard);
        }
    }

    public static final List<Word> WORDS = List.of(
            Word.of("bữa ni|bữa nay|hôm ni|bua ni|bua nay|hom ni", "hôm nay"), Word.of("bữa tê|bua te", "ngày kia"),
            Word.of("sáng ni|sang ni", "sáng nay"), Word.of("trưa ni|trua ni", "trưa nay"), Word.of("chiều ni|chieu ni", "chiều nay"), Word.of("tối ni|toi ni", "tối nay"),
            Word.of("tuần ni|tuan ni", "tuần này"), Word.of("tháng ni|thang ni", "tháng này"), Word.of("năm ni|nam ni", "năm nay"), Word.of("bây chừ|bay chu", "bây giờ"));

    private RegionalTimeWords() {
    }
}
