package vn.botnhacviec.feature.constants;

import java.util.regex.Pattern;

/** Chữ hay đứng ở chỗ tên người nhưng không phải tên. */
public final class PersonNamePatterns {

    public static final int MAX_WORDS = 3;
    /** Bỏ dấu rồi vẫn không trùng tên ai. */
    public static final Pattern NEVER = Pattern.compile("(?:ai|vi|khong|co|da|cai|khoan|tien|moi nguoi|ca nhom|cua|quy|toi|tui|no|ho|bot|chua|nay|cho|dang|se|shop|tiem|mua|toi da|tat ca)(?: .*)?");
    /** Trùng tên Quân, Phong, Tuấn, Thắng, An… khi bỏ dấu, nên phải xét cả dấu. */
    public static final Pattern ACCENTED = Pattern.compile("(?iuU)(?:mình|em|anh|chị|chi|tớ|tháng|tuần|ăn|đi|hôm|thẻ|quán|phòng|hàng|chợ|cửa|đường|cổng|nhà|sân)(?: .*)?");
    /** Các chữ trên khi gõ không dấu, chữ thường. */
    public static final Pattern UNACCENTED = Pattern.compile("(?:minh|em|anh|chi|to|thang|tuan|an|di|hom|the|quan|hang|cua|duong|cong|nha|san)(?: .*)?");

    private PersonNamePatterns() {
    }
}
