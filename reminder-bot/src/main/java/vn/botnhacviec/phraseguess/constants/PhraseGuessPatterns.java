package vn.botnhacviec.phraseguess.constants;

import java.util.List;
import java.util.regex.Pattern;

public final class PhraseGuessPatterns {

    /** Việc chỉ để xem, chắc thì làm luôn không cần bấm. */
    public static final Pattern VIEW_ACTION = Pattern.compile(".*(?:QUERY|LIST|REPORT|STATUS|HELP|SHOW|STOCK|HISTORY|COMPARE|EXPLAIN|BALANCE|DAILY|LARGEST|CHART|COST)");
    /** Câu là nội dung để ghi, không phải ra lệnh. */
    public static final Pattern CONTENT_ACTION = Pattern.compile("other|(?!NOTE_).*_(?:ADD|APPEND)");

    /** Con số viết sẵn trong câu chuẩn, ví dụ “70% thì báo mình”. */
    public static final Pattern LITERAL_NUMBER = Pattern.compile("[0-9]+(?:[.,][0-9]+)*");
    /** Chỗ trống trong câu chuẩn của tính năng: {WHO}, {WHAT2}. */
    public static final Pattern FEATURE_PLACE = Pattern.compile("\\{([A-Z]+)(\\d?)}");

    /** Con số thay bằng # để không học thuộc số. Bốn mẫu đầu phải giống hệt scripts/intent-model/model.mjs. */
    public static final Pattern NUMBER = Pattern.compile("[0-9]+[0-9.,:/hk%]*");
    public static final Pattern NOT_LETTER = Pattern.compile("[^\\p{L}#\\s]");
    public static final Pattern SPACES = Pattern.compile("\\s+");
    public static final Pattern MARKS = Pattern.compile("\\p{M}");
    public static final Pattern DIGITS = Pattern.compile("[0-9]+");
    public static final Pattern OUTER_PUNCTUATION = Pattern.compile("^[,.!?;:\"“”()]+|[,.!?;:\"“”()]+$");
    public static final Pattern STOP_AFTER = Pattern.compile(".*[,.!?;:]$");

    /** Ước ao, giả định, mới tính mua: không phải chuyện đã xảy ra nên không đoán. Đọc trên câu bỏ dấu. */
    public static final Pattern MAKE_BELIEVE = Pattern.compile("(?:.* )?(?:uoc gi|uoc chi|gia ma|gia nhu|phai chi|gia su|nam mo|mo thay|trung so)\\b.*|neu (?:minh |toi |tui )?(?:co|la|giau)\\b.*|(?:(?:minh|toi|tui|dang|chac) )*(?:tinh|dinh|sap|du dinh|se) (?:mua|sam|dat|vay|muon|cho|tra)\\b.*");

    /** {WHAT} hoặc {WHEN:hôm nay} trong câu lệnh chuẩn. */
    public static final Pattern PLACE = Pattern.compile("\\{([A-Z]+)(:[^}]*)?}");
    public static final Pattern LINK = Pattern.compile("(?:https?://|www\\.)\\S+|\\b[a-z0-9-]+\\.(?:vn|com|net|org)/\\S+", Pattern.CASE_INSENSITIVE);
    /** Từ đệm hay dính ở hai đầu phần nhặt được. */
    public static final Pattern LOOSE_ENDS = Pattern.compile("^(?:(?:cái|vụ|chuyện|món|là|thì)\\s+)+(?=\\S)|(?:\\s+(?:ấy|đó|này|ni|nớ|rứa|vậy|nhé|nha|nghen|nghe|hí|thôi|luôn|với|và|là|thì|giúp|giùm|hộ))+$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    public static final Pattern NOT_THAT_ONE = Pattern.compile("(?iu)^(.*?)(?<!\\p{L})(?<!chứ )(?:không phải|đâu có|đâu phải|chẳng phải|không còn)(?: ở| là| để)* [^,]{2,40},\\s*(?=\\S)");
    /** Chữ chỉ thay cho tên việc, đứng một mình thì chưa biết là gì. */
    public static final Pattern PRONOUN = Pattern.compile("(?:nó|đó|này|kia|ấy|cái (?:đó|này|kia|ấy)|vụ (?:đó|này)|việc (?:đó|này)|gì|mấy|bao nhiêu)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    /** Câu nói tiếp chỉ mục nói trước, không phải mục mới nhất. */
    public static final Pattern FIRST_ONE = Pattern.compile("(?iu)(?<!\\p{L})(?:cái|khoản|lịch|vụ) (?:đầu tiên|đầu|thứ nhất|trước đó|trước)(?!\\p{L})");
    /** “115k mới đúng” không bao giờ là giờ hẹn. */
    public static final Pattern AMOUNT_OF_MONEY = Pattern.compile("(?iu)[\\d.,]+\\s*(?:k|tr|triệu|nghìn|ngàn|đ|đồng)\\d*");
    /** “85 mới đúng” sau khi ghi nhiều món: chưa rõ là 85 nghìn hay món nào, để phần lõi hỏi. */
    public static final Pattern BARE_NUMBER = Pattern.compile("\\d{1,3}");
    /** Kể chuyện đã qua thì không phải lời dời lịch. */
    public static final Pattern PAST_DAY = Pattern.compile("(?iu)(?<!\\p{L})(?:hôm qua|tối qua|đêm qua|hôm kia|tuần trước|bữa qua)(?!\\p{L})");
    /** Lời chỉ chung chung, không phải tên mục. */
    public static final Pattern NOT_A_NAME = Pattern.compile("(?iu)(?:(?:cái|khoản|lịch|vụ|việc|món|ghi chú|số|tiền)\\s*)*(?:(?:vừa|mới|sau|cuối|đầu|trước|thứ|lúc nãy|hồi nãy|nãy|này|đó|kia|ấy|nó|giờ)(?:\\s.*)?)?");
    /** “Thêm mua sữa vào danh sách”: chữ mua là thừa. */
    public static final Pattern BUYING = Pattern.compile("^(?:(?:cần|đi|nhớ) )?mua(?: thêm)? (?=\\S)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    /** Một cách nói ngày giờ của vùng miền, giới trẻ hay tiếng Anh, và cách nói mà bộ đọc thời gian hiểu. */
    public record TimeWord(Pattern said, String standard) {
        private static TimeWord of(String said, String standard) {
            return new TimeWord(Pattern.compile("(?<![\\p{L}\\d])(?:" + said + ")(?![\\p{L}\\d])", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE), standard);
        }
    }

    public static final List<TimeWord> TIME_WORDS = List.of(
            TimeWord.of("bữa ni|hôm ni|bữa nay|hnay|hn|today", "hôm nay"), TimeWord.of("bữa tê|mốt|ngày mốt", "ngày kia"), TimeWord.of("bữa qua|hqua|yesterday", "hôm qua"),
            TimeWord.of("ngmai|tomorrow", "mai"), TimeWord.of("ni", "này"), TimeWord.of("sáng này", "sáng nay"), TimeWord.of("trưa này", "trưa nay"), TimeWord.of("chiều này", "chiều nay"),
            TimeWord.of("tối này", "tối nay"), TimeWord.of("this month|thg này", "tháng này"), TimeWord.of("thg trc|thg trước|tháng rồi", "tháng trước"), TimeWord.of("this week", "tuần này"),
            TimeWord.of("next week|tuần tới", "tuần sau"), TimeWord.of("tuần trc|tuần rồi", "tuần trước"), TimeWord.of("weekend", "cuối tuần"), TimeWord.of("cn", "chủ nhật"), TimeWord.of("t2", "thứ 2"),
            TimeWord.of("t3", "thứ 3"), TimeWord.of("t4", "thứ 4"), TimeWord.of("t5", "thứ 5"), TimeWord.of("t6", "thứ 6"), TimeWord.of("t7", "thứ 7"), TimeWord.of("ngày nào cũng|mọi ngày", "mỗi ngày"),
            TimeWord.of("sáng nào cũng", "mỗi sáng"), TimeWord.of("tối nào cũng", "mỗi tối"));

    private PhraseGuessPatterns() {
    }
}
