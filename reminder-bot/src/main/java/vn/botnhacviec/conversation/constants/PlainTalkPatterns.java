package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/**
 * Mẫu nhận ra câu kể chuyện, tin dán từ nơi khác và con số không phải là tiền.
 * Các mẫu có hậu tố FOLDED dùng cho câu đã bỏ dấu, mẫu còn lại dùng cho câu chữ thường còn dấu.
 */
public final class PlainTalkPatterns {

    private static final String VIETNAMESE = "(?iuU)";

    public static final Pattern ONE_TIME_CODE_FOLDED = Pattern.compile("(?s).*\\botp\\b.*");
    public static final Pattern VERIFICATION_NOTICE_FOLDED = Pattern.compile("(?s).*\\bma xac (?:thuc|minh)\\b.*");
    public static final Pattern CODE_DIGITS = Pattern.compile("(?s).*(?<!\\d)\\d{4,8}(?!\\d).*");
    public static final Pattern NOTICE_WORDS_FOLDED = Pattern.compile(
            "(?s).*\\b(?:quy khach|qk|hieu luc|dich vu|giao dich|khong cung cap|khong chia se|dang nhap|dang ky)\\b.*");

    /** “(QC) …”, “[TB] …”, “soạn V gửi 9113”: tin nhà mạng gửi hàng loạt. */
    public static final Pattern ADVERTISEMENT_FOLDED = Pattern.compile(
            "(?s)^\\W*(?:[\\[(]\\s*(?:qc|tb)\\s*[\\])]).*|.*\\bsoan(?: tin)? \\S{1,12}(?: \\S{1,8})? gui \\d{3,5}\\b.*"
                    + "|.*\\b(?:quy khach|thue bao)\\b.*\\b(?:uu dai|khuyen mai|mien phi|trung thuong|chi tiet lh|tran trong)\\b.*"
                    + "|.{50,}(?:\\(link\\)|https?://|\\bmo (?:vi|app)\\b|\\bnap the\\b).*\\b(?:uu dai|khuyen mai|het han|voucher|gia han goi)\\b.*"
                    + "|.{30,}\\b(?:uu dai|khuyen mai|het han|voucher|gia han goi)\\b.*(?:\\(link\\)|https?://|\\bmo (?:vi|app)\\b).*");

    /** Con số đi với đơn vị đo, không phải tiền: 12000 km, 1000 chữ, 65 kg. */
    public static final Pattern MEASURED_NUMBER_FOLDED = Pattern.compile(
            "(?<![\\d.,])\\d[\\d.,]* ?(?:km|cay so|kg|kilogam|ki lo|met|m2|m3|cm|buoc(?: chan)?|vong|trang|chu(?! nhat)|ky tu|luot|view|like|follow|tuoi|do c|phan tram|%|kwh|calo|kcal|mah|mb|gb)(?![\\p{L}\\d])");
    /** “viết đoạn văn 1000 từ”: chỉ coi là số từ khi đang nói về bài viết, vì “1000 từ Nam” là nhận tiền. */
    public static final Pattern WORD_COUNT_FOLDED = Pattern.compile(
            "\\b(?:viet|doan van|bai van|bai viet|bai luan|dich|dai|tom tat)\\b.*?(\\d[\\d.,]* tu)(?![\\p{L}\\d])");

    /** Tiền trong chuyện của người khác, điều ước hoặc câu hỏi giả sử. */
    public static final Pattern NOT_MY_MONEY_FOLDED = Pattern.compile(
            ".*\\b(?:phim|bo phim|ca si|cau thu|doi bong|cong ty (?:do|kia|no)|quan (?:do|kia)|ben (?:do|kia|no)|nguoi ta)\\b.*\\bdoanh thu\\b.*"
                    + "|.*\\b(?:gia ma|gia nhu|uoc gi|uoc co)\\b.*"
                    + "|.*\\b(?:thi sao|lam sao|nhu the nao|sao nhi|sao ta)[?!. ]*$");
    /** “wifi nhà là 88888888”: dãy số đứng sau tên một loại mã. */
    public static final Pattern NUMBER_IS_A_CODE_FOLDED = Pattern.compile(
            "^(?:cai )?(?:wifi|pass|mat khau|mk|ma|so (?:may|nha|phong|the|tai khoan|hop dong|dien thoai)|stk|sdt|pin|mssv|cccd|cmnd|bien so)\\b.*(?:\\bla|[:=]) *\\d{4,}(?: .*)?$");
    public static final Pattern SAVED_MONEY_FOLDED = Pattern.compile(".*\\b(?:de danh|tiet kiem) (?:duoc|dc|them)\\b.*\\d.*");

    /** “A là B” nhưng chỉ là kể chuyện, nhận xét hoặc lời người khác nói. */
    public static final Pattern STORY_SUBJECT = Pattern.compile(VIETNAMESE
            + "^(?:tôi|tớ|tao|chúng (?:ta|tôi|mình|nó)|bọn (?:mình|họ|nó)|(?:anh|chị|cô|ông|bà|cậu|em|bác|chú) (?:ấy|ta)|họ|hắn|nó|bạn|mọi người|người ta|đó|đây|đấy"
            + "|(?:em|anh|chị|mẹ|bố|cha|ba|vợ|chồng|con|bạn)(?: trai| gái)? (?:của )?(?:tôi|anh ấy|cô ấy|họ|ông ta|bà ta|ông ấy|bà ấy)|tom|mary)\\b.*");
    public static final Pattern STORY_VERB_BEFORE_IS = Pattern.compile(VIETNAMESE
            + "^.*\\b(?:nói|nghĩ|tưởng|bảo|kể|biết|tin|hy vọng|hi vọng|quyết định|cho|nghe|thấy|sợ|e|chung|tốt hơn|thà|nhất|thật|thực sự|đúng|chẳng khác gì|hình như|có lẽ|có vẻ|tối đa|tối thiểu|coi như|xem như)(?: rằng)? là\\b.*");
    public static final Pattern STORY_AFTER_IS = Pattern.compile(VIETNAMESE
            + "^[^=]*?\\blà (?:một|những|các|rất|quá|vì|do|tại|để|sẽ|đã|đang|phải|nó|họ|tôi|chúng|mệt|vui|buồn|chán|vàng|hết|xong|đủ|đúng|sai|được|bệnh)\\b.*");
    public static final Pattern DEADLINE_STATEMENT_FOLDED = Pattern.compile(
            ".*\\b(?:han|deadline|den han|het han)\\b.*\\bla (?:thu [2-7]|chu nhat|ngay|mai|cuoi (?:tuan|thang)|\\d{1,2}/\\d).*");
    public static final Pattern LEAVE_IT_THERE_FOLDED = Pattern.compile("^(?:thoi|a thoi|ma thoi)\\b.*|.*\\b(?:o tai|song o) (?:mot|nhung|cac)\\b.*");

    /** “mai mưa thì nhắc mang ô”: lời nhắc phụ thuộc vào trời. */
    public static final Pattern WEATHER_CONDITION = Pattern.compile(VIETNAMESE
            + "^.*\\b(?:mưa|nắng|nóng|lạnh|rét|bão|nồm|\\d+ độ)\\b.*?\\bthì\\b.*\\b(?:nhắc|báo|gọi|nhớ|kêu)\\b.*");
    public static final Pattern WEATHER_CONDITION_FOLDED = Pattern.compile(
            "^.*\\b(?:troi mua|co mua|troi nang|nong qua|troi lanh|troi ret|\\d+ do)\\b.*?\\bthi\\b.*\\b(?:nhac|bao|goi|keu)\\b.*");

    /** “hôm nay còn tiêu được bao nhiêu”: hỏi phần còn lại, khác với “hôm nay tiêu bao nhiêu”. */
    public static final Pattern ASK_ALLOWANCE_FOLDED = Pattern.compile(
            "^(?:(?:hom nay|hnay|nay|mai|bay gio|gio|moi ngay|tu gio|thang nay|cuoi tuan nay)[, ]+)?(?:minh |toi |tui )?"
                    + "(?:(?:con|nen) )?(?:(?:tieu|xai|chi)(?: them| tiep)? (?:duoc|dc)|(?:duoc|dc|duoc phep) (?:tieu|xai|chi)(?: them)?)"
                    + "(?: them| nua)? (?:bao nhieu|bao nhiu|nhieu|nhiu|bn|may)(?: tien)?(?: nua| moi ngay| mot ngay| 1 ngay)*[? ]*$");

    /** Nói một hơi dài, không có số hay dấu hai chấm: gần như luôn là kể chuyện, không phải thông tin cần lưu. */
    public static final Pattern LONG_TALK = Pattern.compile("(?s)^(?!.*[:=\\d])(?:\\S+\\s+){15,}\\S+$");

    private PlainTalkPatterns() {
    }
}
