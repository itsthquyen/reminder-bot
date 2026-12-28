package vn.botnhacviec.language.constants;

import java.util.List;
import java.util.Map;

/** Danh sách từ mà bộ đọc ngày giờ dựa vào. */
public final class TimeParserWords {

    /** "thứ" và "chủ" phải đúng dấu, không phải "thử", "thư", "chú". */
    public static final String WEEKDAY_PREFIX = "thứ";
    public static final String SUNDAY_PREFIX = "chủ";
    /** Thứ viết bằng chữ, từ thứ hai tới thứ bảy. */
    public static final List<String> WEEKDAY_NAMES = List.of("hai", "ba", "tu", "nam", "sau", "bay");

    /** Dạng có dấu đúng của các từ dễ nhầm (khi người dùng gõ có dấu). */
    public static final Map<String, List<String>> ACCENTED = Map.of(
            "sang", List.of("sáng"),
            "trua", List.of("trưa"),
            "chieu", List.of("chiều"),
            "toi", List.of("tối"),
            "dem", List.of("đêm"),
            "khuya", List.of("khuya"),
            "moi", List.of("mỗi"),
            "cac", List.of("các"),
            "mot", List.of("mốt"),
            "hang", List.of("hàng", "hằng"));

    /** Từ mở đầu câu kiểu "nhắc tôi…", "nhớ giùm mình…" (khóa = không dấu, giá trị = dạng có dấu hợp lệ). */
    public static final Map<String, List<String>> PREFIX_FIRST = Map.of(
            "nhac", List.of("nhắc"),
            "nho", List.of("nhớ"));
    public static final Map<String, List<String>> PREFIX_NEXT = Map.of(
            "nho", List.of("nhở", "nhớ"),
            "toi", List.of("tôi"),
            "minh", List.of("mình"),
            "giup", List.of("giúp"),
            "gium", List.of("giùm"),
            "ho", List.of("hộ"),
            "tui", List.of("tui"),
            "em", List.of("em"),
            "voi", List.of("với"));

    public static final List<String> LEADING_FILLER = List.of(
            "nhắc nhở", "nhắc", "nhac nho", "nhac", "nhớ", "nho", "giúp", "giup", "hộ", "ho",
            "tôi", "toi", "mình", "minh", "tui",
            "lúc", "luc", "là", "la", "để",
            "de", "rằng", "rang", "nhé", "nhe",
            "nha");
    public static final List<String> TRAILING_FILLER = List.of(
            "vào lúc", "vao luc", "lúc", "luc", "vào", "vao",
            "nhé", "nhe", "nha", "nhá", "nhen",
            "và",
            "va");

    private TimeParserWords() {
    }
}
