package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu EverydayText dùng để nhận ý. Biên dịch sẵn một lần. */
public final class EverydayTextPatterns {

    public static final String F = "(?iuU)";
    public static final String AMT = "(\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))(?![\\p{L}\\d]))";
    public static final Pattern ASKING = Pattern.compile("(?U).*\\b(?:bao nhiêu|mấy|ở đâu|đâu|gì|nào|không|chưa|thế nào|ra sao|ai|xem|tìm|danh sách|tiến độ)\\b.*");
    public static final Pattern CHANGING = Pattern.compile("(?U).*\\b(?:xóa|xoá|hủy|huỷ|sửa|đổi|dời|đặt|thêm|ghi|lưu|tạo|chuyển|trả|mượn|vay|đồng ý|xác nhận|khóa|khoá|bật|tắt|nhắc|học|quên|rút|nạp|góp|mua|bán|kết thúc|bắt đầu|đăng nhập|liên kết|pin|mật khẩu|chọn|giao|gửi)\\b.*");
    // ------------------------------------------------------------------ ghi tiền

    public static final String THIRD = "(?:hàng xóm|người ta|bạn (?:mình|tôi|tui|cùng lớp|cùng phòng|gái|thân)?|đồng nghiệp|thằng bạn|con bạn|đứa bạn|sếp)";
    public static final Pattern NOT_MINE = Pattern.compile(F
            + "^(?:nghe (?:bảo|nói|đồn|đâu)|thấy (?:bảo|nói)|ước gì|giá như|giá mà|sang năm|năm sau|tuần sau|tháng sau)\\b.*"
            + "|.*\\b(?:bảo|kể|khoe|đồn|nói)(?: là| rằng)? (?:nó|cô ấy|anh ấy|chị ấy|hắn|họ|ổng|bả|cổ|ảnh)\\b.*"
            + "|^(?:nhà )?" + THIRD + "\\b(?!.*\\b(?:cho|tặng|trả|gửi|chuyển|ck|hộ|giúp|giùm|dùm|lì xì|thưởng)\\b).*\\b(?:mua|sắm|tậu|lương|trúng|kiếm|xây|được|bán|ăn)\\b.*"
            + "|.*\\b(?:ghen tị|than nghèo|kinh thật|ghê thật)\\b.*"
            + "|.*\\b(?:tăng|lên|giảm|xuống|sale|hạ)(?: giá)? (?:lên|còn|xuống|tới)\\b.*"
            + "|.*\\b(?:sắp|sẽ) (?:tăng|lên|giảm)\\b.*"
            + "|.*\\b(?:báo giá|niêm yết|rao bán|đang bán|đang sale)\\b.*"
            + "|^(?:tiền|giá|lương|xăng|điện|nước|vàng|phí|học phí)\\b.*\\b(?:lên|xuống|tăng|giảm)(?: (?:còn|tới|thành))? \\d.*"
            + "|.*\\btăng lương\\b.*|^.*\\btiền phạt\\b.*\\blà\\b.*"
            + "|^.*\\b(?:tầm này|dạo này|bây giờ|giờ)\\b.*\\b(?:khoảng|là|tận)\\b (?:\\d).*(?:ấy|đấy|cơ|rồi)?$");
    public static final Pattern NAMED_OTHER = Pattern.compile("^(?:(?:[Tt]hằng|[Cc]on) \\p{L}+|(?:[Cc]hị|[Aa]nh|[Cc]ô|[Cc]hú|[Bb]ác|[Bb]à|[Ôô]ng|[Ee]m) \\p{Lu}\\p{L}*) (?:mới |vừa |đã )?(?:mua|sắm|tậu|lương|trúng|kiếm|xây|được (?:thưởng|tặng|lĩnh|nhận|tăng))\\b(?!.*\\b(?:hộ|giúp|giùm|cho mình|cho tôi)\\b).*");
    public static final Pattern MEASURE = Pattern.compile(F + ".*\\d ?(?:k|nghìn|ngàn) (?:bước|km|cây số|chữ|lượt|view|like|follow|người|calo|gam|điểm)\\b.*");
    public static final Pattern DIALECT_QUESTION = Pattern.compile(F + ".*\\b(?:ăn|mua|tiêu|xài|làm|uống) (?:chi|gì|cái gì) mà (?:hết|tốn|mất|tận).*|.*\\b(?:sao|răng) (?:mà )?(?:hết|tốn|mất|đắt|mắc)\\b.*");
    public static final String ME = "(?:(?:toi|minh|tui|t|to|em|tau|choa|mk) )";
    public static final Pattern HEAD = Pattern.compile(EverydayTextPatterns.F + "^(?:(?:à mà|ờ thì|ừ thì|thì là|ê|này|ơ|ờ|ừm|à ừ|bot ơi|ad ơi)[, ]+)+");
    public static final Pattern TAIL = Pattern.compile(EverydayTextPatterns.F + "(?:[, ]+(?:nhé|nha|nhá|nhe|nghen|hen|hí|hè|hỉ|(?-i:hà)|nè|nì|ạ|nhỉ|nhở|vậy|ta|ha|giùm mình|giúp mình|giúp tôi|hộ mình|dùm mình|với|luôn|đi bạn|bot ơi|đó))+$");
    // ------------------------------------------------------------------ sửa lịch

    public static final Pattern DATEISH = Pattern.compile(EverydayTextPatterns.F + "\\b(?:mai|mốt|kia|nay|thứ|t[2-7]|chủ nhật|cn|tuần|tháng|ngày|rằm|\\d{1,2}/\\d{1,2})\\b");
    public static final Pattern CLOCKISH = Pattern.compile("\\d{1,2}(?:[:hg]| ?giờ| ?gio| rưỡi| ruoi)");
    public static final Pattern PERIODISH = Pattern.compile(EverydayTextPatterns.F + "\\b(?:sáng|trưa|chiều|tối|đêm|sang|trua|chieu)\\b");
    public static final String HOW_MUCH = "(?:bao nhieu|bao nhiu|nhieu|nhiu|may dong|may tien|may|bn|bnh|the nao)(?: tien| dong)?(?: roi| the| nua| hen| ro)*";

    // bareAmount
    public static final Pattern BARE_AMOUNT_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern CHI = Pattern.compile("^chi ");
    public static final Pattern BARE_AMOUNT_PATTERN_2 = Pattern.compile(AMT);

    // amountOnly
    public static final Pattern AMOUNT_ONLY_PATTERN = Pattern.compile("[^\\p{L}\\d]+");

    // near
    public static final Pattern GIO_RUOI = Pattern.compile(F + "(?<!\\d)(\\d{1,2})(?:[:hg]| ?giờ| ?gio| rưỡi| ruoi)");

    // onDate
    public static final Pattern NGAY_THANG_NAM = 
            Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b|\\bngay (\\d{1,2})(?: thang (\\d{1,2}))?(?: nam (\\d{4}))?\\b");

    // period
    public static final Pattern NGAY_QUA_GAN_DAY = Pattern.compile("\\b(\\d{1,3}) ngay (?:qua|gan day|vua roi)\\b");
    public static final Pattern THANG = Pattern.compile("\\bthang (\\d{1,2})(?:/(\\d{4}))?\\b");
    public static final Pattern HOM_QUA_WA_BUA = 
            Pattern.compile(".*\\b(?:hom qua|hom wa|bua qua|bua wa|hqua|hqa|h qua|toi qua|sang qua)\\b.*|^qua .*");
    public static final Pattern HOM_KIA = Pattern.compile(".*\\bhom kia\\b.*");
    public static final Pattern TUAN_TRUOC_ROI_VUA = Pattern.compile(".*\\b(?:tuan truoc|tuan roi|tuan vua roi)\\b.*");
    public static final Pattern TUAN_NAY_MAY_HOM = Pattern.compile(".*\\b(?:tuan nay|may hom nay|may bua nay|may ngay nay)\\b.*");
    public static final Pattern THANG_TRUOC_ROI_VUA = Pattern.compile(".*\\b(?:thang truoc|thang roi|thang vua roi)\\b.*");
    public static final Pattern THANG_2 = Pattern.compile(".*\\bthang\\b.*");
    public static final Pattern HOM_NAY_BUA_NI = Pattern.compile(".*\\b(?:hom nay|bua nay|bua ni|hnay|nay)\\b.*");

    // noun
    public static final Pattern CAI_LICH_NHAC_BAO = 
            Pattern.compile("\\b(?:cai|lich|nhac|bao thuc|hen|cuoc|buoi|viec|do|nay|kia|ay|vua roi|vua dat|hoi nay|luc nay|ngay|sang|chieu|toi|mai|hom nay|di|cua minh|cua toi|gio|giup|minh|cho|no|lai|thoi|a|u|uh|len|xuong)\\b");

    private EverydayTextPatterns() {
    }
}
