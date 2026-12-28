package vn.botnhacviec.daily.constants;

import java.util.regex.Pattern;

/** Mẫu câu DailyInfoService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DailyInfoPatterns {

    public static final Pattern COMMAND = Pattern.compile("^/(thoitiet|tintuc)(?: (.+))?$");
    public static final Pattern SET = Pattern.compile("^(?:doi|dat|chon) (?:noi xem )?thoi tiet (?:sang |thanh |o |tai |la )?(.+)$|^(?:doi|dat|chon) noi xem thoi tiet (?:sang |thanh |la )?(.+)$");
    public static final Pattern NEWS = Pattern.compile("^(?:cho (?:minh |toi )?(?:xem )?|doc |xem |co |hom nay |nay )*(?:tin tuc|tin moi|tin hot|tin nong|tin gi|tin (?:the thao|bong da|kinh te|kinh doanh|tai chinh|chung khoan|the gioi|quoc te|phap luat|giai tri|showbiz|cong nghe|suc khoe|giao duc|thoi su|chinh tri|trong nuoc)|bao|diem tin)(?: moi nhat| moi| nhat| hom nay| sang nay| nay| hot| khong| ko| di| cho (?:minh|toi)(?: nghe)?| nghe)*$"
            + "|^(?!.*\\b(?:nhac|ghi|luu|bat|tat|ban tin|gui|mai|luc|\\d+h\\d*)\\b).*\\b(?:tin tuc|tin nong|thoi su|tin moi nhat|diem bao)\\b.*$"
            + "|^(?:hom nay |nay )?(?:co )?(?:gi|chuyen gi|tin gi) (?:hot|moi|dang chu y)(?: hom nay| nay| khong| ko| the)*$");
    public static final Pattern TOPIC = Pattern.compile("\\b(the thao|bong da|kinh te|kinh doanh|tai chinh|chung khoan|the gioi|quoc te|phap luat|giai tri|showbiz|cong nghe|suc khoe|giao duc|thoi su|chinh tri|trong nuoc)\\b");
    /** Dấu hiệu hỏi thời tiết. "mua" không dấu có thể là mua hàng nên chỉ nhận chữ "mưa" có dấu hoặc cụm rất rõ. */
    public static final Pattern WEATHER = Pattern.compile("(?iuU)thời tiết|thoi tiet|dự báo|\\b(?:có|sẽ|bị|lại) (?:mưa|nắng|bão)\\b|\\bmưa (?:không|ko|k|hông|to)\\b|(?:trời|troi) .*(?:sao|thế nào|the nao|lạnh|nóng|nắng|mưa|đẹp|độ)"
            + "|\\b(?:lạnh|nóng|nắng) (?:không|ko|lắm không)|bao nhiêu độ|bao nhieu do|mấy độ|(?:mang|cầm|đem) (?:theo )?(?:ô|dù|áo mưa)\\b|^(?:mai|hom nay|nay|chieu nay|toi nay) co mua (?:khong|ko|k)$"
            + "|nhiệt độ|khí hậu|khả năng mưa|\\bngoài trời\\b|\\b(?:có|sẽ) .*\\btuyết\\b");
    /** "có cần mang áo khoác không": chỉ là hỏi thời tiết khi đây là câu hỏi. */
    public static final Pattern GEAR = Pattern.compile("(?iuU)\\b(?:cần|nên|phải|khỏi)(?: có| phải)?(?: mang| mặc| đem| cầm| dùng| bôi| đeo)?(?: theo)?(?: cái)? (?:ô|dù|áo mưa|áo khoác|áo ấm|áo len|kem chống nắng|kính râm)\\b.*(?:\\b(?:không|ko|k|hông|chưa)|\\?)$");
    /** Tên nơi có chữ trùng từ chỉ thời gian hoặc con số. */
    public static final Pattern TRICKY_PLACE = Pattern.compile("(?iuU)\\b(Mai Châu|Ba Vì|Ba Bể|Ba Đình|Ba Tri|Bảy Núi|Hai Bà Trưng|Năm Căn)\\b");
    public static final Pattern NOT_WEATHER = Pattern.compile("(?iuU)nhắc|nhac |\\bghi\\b|lưu|luu |note|bản tin|\\d ?(?:k|tr|đ|triệu|nghìn)\\b|nước|sốt|tủ lạnh|máy lạnh|điều hòa|cơ thể|\\blò\\b|(?:bật|mở|tắt|tăng|giảm|chỉnh|đặt) nhiệt độ");
    public static final Pattern WORDS = Pattern.compile("(?iuU)\\b(?:thời tiết|thoi tiet|dự báo|trời|troi|hôm nay|hom nay|ngày mai|ngay mai|mai|mốt|ngày kia|ngay kia|cuối tuần|cuoi tuan|tuần này|tuan nay|tuần tới|sáng|chiều|tối|trưa|đêm|nay|này|sao|thế nào|the nao|ra sao|như nào|bao nhiêu độ|bao nhieu do|mấy độ|có|co|sẽ|bị|lại|cần|phải|nên|mưa|mua|nắng|lạnh|nóng|bão|đẹp|lắm|không|khong|ko|k|hông|mang|cầm|đem|theo|ô|dù|áo mưa|đi|ở|tại|o|tai|ngoài|xem|cho|mình|tôi|tui|biết|ta|nhỉ|nhé|là|gì|thì|thứ \\p{L}+|thứ \\d|chủ nhật|hai|ba|tư|năm|sáu|bảy|to|nhiều|như|hiện|hiện tại|hiện nay|bây giờ|giờ|lúc|vào|của|ngay|trong|tuần|tới|sau|nữa|lát|buổi|ngày|nhiệt độ|khí hậu|điều kiện|khả năng|phải không|hay|hơn|làm ơn|vui lòng|hãy|kiểm tra|báo cáo|nói|bên|mặc|dùng|bôi|đeo|áo khoác|áo ấm|áo len|kem chống nắng|kính râm|thấy|tuyết|nào|đang|rơi|nơi|đây|chi tiết|tóm tắt|hỏi|được|bạn|bot|nhé|ạ|vậy|thế|giúp|tháng|cả|mấy|những|các|ẩm|ướt|mát|ấm|rét|âm u|u ám)\\b");

    // reply
    public static final Pattern ENDING_PUNCTUATION = Pattern.compile("[?!.]+$");
    public static final Pattern BAT_KY_CU_TAT = Pattern.compile("(?iuU)\\b(?:bất kỳ|bất cứ|tất cả)\\b");
    public static final Pattern HOME_RSS = Pattern.compile("home\\.rss$");
    public static final Pattern NOT_LETTER_OR_SPACE = Pattern.compile("[^\\p{L} ]");
    public static final Pattern TAI_DI_THOI_TIET = Pattern.compile(".*\\b(?:o|tai|di)\\b.*|.*thoi tiet .+");
    public static final Pattern NGAY_KIA_MOT = Pattern.compile(".*\\b(?:ngay kia|ngay mot)\\b.*");
    public static final Pattern MOT = Pattern.compile("(?iuU).*\\bmốt\\b.*");
    public static final Pattern MAI = Pattern.compile(".*\\bmai\\b.*");
    public static final Pattern THU_HAI_BA_TU = Pattern.compile("\\bthu ([2-7]|hai|ba|tu|nam|sau|bay)\\b|\\b(chu nhat|cn)\\b");
    public static final Pattern TUAN_SAU_TOI = Pattern.compile(".*\\btuan (?:sau|toi)\\b.*");
    public static final Pattern TUAN_MAY_NGAY_TOI = Pattern.compile(".*\\b(?:tuan|may ngay toi)\\b.*");

    // dated
    public static final Pattern NGAY_THANG = Pattern.compile("\\b(?:ngay )?(\\d{1,2})(?:/| thang )(\\d{1,2})\\b");

    // find
    public static final Pattern TP_HCM_HO_CHI = Pattern.compile("(?:tp ?)?(?:hcm|ho chi minh)|sai ?gon|tphcm");

    private DailyInfoPatterns() {
    }
}
