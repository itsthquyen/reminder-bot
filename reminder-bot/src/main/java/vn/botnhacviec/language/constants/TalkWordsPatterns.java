package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Lời đưa đẩy. Phải so chữ có dấu: bỏ dấu thì “thì” thành “thi”, “đó” thành “đồ”, “giờ” thành “giỏ”. */
public final class TalkWordsPatterns {

    private static final String TALK = "à|á|ờ|ơ|ừ|ừm|uh|ơi|ê|nè|nhé|trời|đất|chết|nhầm|nham|lộn|sai|quên|rồi|thật|thực|ra|tình|là|thì|mà|nói|ngắn|gọn|chung|nhân|tiện|sẵn|đây|hình|như|chắc|kiểu|răng|bây|giờ|hiện|đang|vừa|mới|lại|nó|cái|đó|này|alo|hey|bot|h|bh|bi|nghĩ|nhớ|chợt|tự|nhiên|chừ";

    public static final Pattern ONLY_TALK = Pattern.compile("(?:(?:" + TALK + ")(?:[, ]+|$))+");
    public static final Pattern STATEMENT = Pattern.compile("(.+?) là .+");
    public static final Pattern ONLY_ASKING = Pattern.compile("(?:(?:à|ờ|ừm|uh|ơi|ấy|chừ|alo|chợt|nhớ|ra|thiệt|tình|thật|nói|chung|thế|này|đại|khái|tầm|lc|vào|vô|chuyển|dời|quyết|chốt|tui|tôi|em|cho|thêm|rồi|xin|quên|mới|phải|đúng|qua|được|thay|vì|giờ|h|m|mk|kk|pls|nha|nhá|nhoa|nka|ik|bạn|bot|thôi|thoi|thui|khoan|hẵng|hẳng|vậy|nữa|một|việc|lúc|trong|mà|thì|là|tới|hãy|nhé|đi|giúp|hộ|mình|nhắc|lại|sau|cái|nó|đó|này|\\d+)(?:[, ]+|$))+");
    public static final Pattern REMIND_AGAIN = Pattern.compile("nhắc lại(?: cho)?(?: mình| tôi| tui| em)?(?: nhé| nha| đi| giúp)*");

    /** Quanh số tiền chỉ toàn lời đưa đẩy, dài từ ba chữ: “thêm cái này nữa, 90k thôi, cứ thế đi”. */
    public static final Pattern ONLY_AROUND_MONEY = Pattern.compile("(?:(?:" + TALK + "|tưởng|chứ|hay|hồi|nãy|hôm|hum|bữa|trước|trc|tr|mua|có|mất|hết|tháng|chỉ|quá|thêm|nữa|thôi|thoi|cứ|thế|vậy|đi|nhá|nha|giúp|hộ|dùm|bạn|mình|trong|tiêu|đặt|tối|đa|khoảng|cỡ|tầm|cho|với|luôn|ok|oke|nghe|để)(?:[, ]+|$)){3,}");

    public static final Pattern MOVING = Pattern.compile(".*(?<!\\p{L})(?:lùi|dời|đổi|chuyển|đẩy|hoãn|sửa|hẹn|chỉnh|kéo|đặt|để)(?: lại| giờ| lịch| nó| cái|$).*");

    /** “Bằng lái để ở ngăn kéo” sau khi nói về cái kéo: món khác, không phải chỗ mới của cái kéo. Đọc trên câu còn dấu. */
    public static final Pattern ANOTHER_THING = Pattern.compile("(?iu)(?!.*,)(?!(?:không|chẳng|hông|ko|đâu|giờ|nay|bây|thôi|nhầm|mới|vừa|đã|à|ờ|ê|ừ|nè|này|nó|mình|em|tui|tôi|vợ|chồng|mẹ|bố|ba|má|con|anh|chị|bà|ông|để|cất|bỏ|chuyển|dời|đổi|lại|chỗ|hồi|cho|bot|nói|thật|thiệt|chừ|sẵn|tiện|rồi|thì)(?!\\p{L}))\\p{L}+(?: \\p{L}+){0,3} (?:để|cất|nằm) (?:ở |trong |vào |trên |dưới )?\\p{L}.*");

    private TalkWordsPatterns() {
    }
}
