package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Câu nói tiếp mà phần lõi hay đọc nhầm thành mục mới. Đọc trên câu bỏ dấu, trừ chỗ ghi khác. */
public final class ContextTalkPatterns {

    /** Lời dẫn đứng trước ý chính: “à mà quên, …”. */
    private static final String LEAD = "(?:.*[ ,])?";
    private static final String END = "(?: (?:di|nhe|nha|nghe|giup|ho|minh|tui|em|luon|kieu|a|cai|co|thoi|hen))*(?:,[^\\d]*)?";
    private static final String CLOCK = "\\d{1,2}(?:h\\d{0,2}|:\\d{2}| gio)(?: ruoi)?(?: (?:sang|trua|chieu|toi))?";
    private static final String DATE = "(?:ngay )?(?:mai|kia|\\d{1,2}/\\d{1,2})|thu (?:[2-7]|hai|ba|tu|nam|sau|bay)|chu nhat";
    private static final String WHEN = "((?:" + CLOCK + ")(?: (?:" + DATE + "))?|(?:" + DATE + ")(?: (?:luc |tam )?(?:" + CLOCK + "))?)";

    /** “Thôi nhắc lúc 20h nhé”, “tới 23/12 hãy nhắc”: không nêu việc gì nên là giờ mới của lịch vừa nói. */
    public static final Pattern NEW_TIME = Pattern.compile(LEAD + "nhac (?:lai )?(?:minh |tui |em )?(?:luc|vao|tam) " + WHEN + "(?: thay vi (?:gio|ngay) (?:do|cu|kia))?" + END + "|" + LEAD + "(?:toi |den )?" + WHEN + " (?:hay|hang|moi) nhac" + END);
    /** “Mai hãy nhắc, lúc 20h”: ngày và giờ nằm ở hai vế. */
    public static final Pattern NEW_DAY_AND_TIME = Pattern.compile(LEAD + "(" + DATE + ") (?:hay|hang|moi) nhac(?: minh| tui)?,? (?:luc |tam |vao )?(" + CLOCK + ")" + END);
    public static final String MOVE_TO_BOTH = "dời sang %s %s";
    public static final String MOVE_TO = "dời sang %s";
    /** “Nhắc trước 45 phút cho chắc”, “còn 45 phút nữa tới giờ thì nhắc”. */
    public static final Pattern EARLY = Pattern.compile("(?!.*(?:\\dh|:\\d|/\\d))(?:" + LEAD + "(?:nhac|bao|goi|keu|hu)(?: \\S+){0,3}? (?:truoc|som)(?: \\S+){0,3}? (\\d{1,3} (?:phut|tieng))\\b.*|" + LEAD + "(?:truoc|con)(?: \\S+){0,3}? (\\d{1,3} (?:phut|tieng))(?: nua)?(?: toi gio)? (?:thi|hay|hang) (?:nhac|bao|keu)" + END + ")");
    public static final String REMIND_EARLY = "nhắc trước %s";
    /** “Vụ này bỏ giúp”, “cái vừa đặt bỏ luôn nhé”, “gỡ cái nhắc vừa rồi”. */
    public static final Pattern DROP_IT = Pattern.compile(LEAD + "(?:vu|cai|lich|viec|hen) (?:do|nay|(?:vua|moi) (?:dat|tao|roi)) (?:thi )?(?:bo|huy|xoa|dep)" + END + "|" + LEAD + "(?:go|xoa|bo|huy|rut) (?:cai )?(?:nhac|hen) (?:do|nay|vua roi|moi roi|vua dat|moi dat)" + END);
    public static final Pattern EVERY_WEEK = Pattern.compile(LEAD + "(?:moi )?tuan (?:1|mot) lan" + END + "|" + LEAD + "tuan nao cung (?:nhac|vay|the|keu)" + END);
    public static final String WEEKLY = "lặp lại mỗi tuần";
    public static final Pattern EVERY_DAY = Pattern.compile(LEAD + "(?:ngay|hom|bua) nao cung (?:nhac|vay|the|keu)" + END);
    public static final String DAILY = "lặp lại mỗi ngày";

    /** “Y như hôm qua nhé”, “lặp lại hôm qua”, “như mọi hôm”: ghi thêm khoản mới, không sửa khoản vừa ghi. */
    private static final String SAME = "(?:(?:thi|cu|van|lai|hom nay|chac) )*(?:y nhu|y het|y chang|giong|giong nhu|giong het|giong y|nhu|het nhu|lap lai)(?: (?:cua|luc|ngay))? ";
    public static final Pattern LIKE_YESTERDAY = Pattern.compile(SAME + "hom qua" + END);
    public static final Pattern AS_ALWAYS = Pattern.compile(SAME + "moi (?:hom|khi|ngay|bua|lan)" + END);
    public static final String REPEAT_YESTERDAY = "ghi như hôm qua";
    public static final String REPEAT_USUAL = "ghi như mọi khi";
    /** “Góp ý: nút hoàn tác khó thấy”: nói với người làm bot, không phải nói tiếp chuyện cũ. */
    public static final Pattern TO_THE_MAKER = Pattern.compile("^(?:gop y|phan hoi|feedback|de xuat|bao loi|bao bug)\\b.*");
    /** “Không trả gì, xóa giúp”. */
    public static final Pattern NOT_PAID = Pattern.compile(ContextTalkConstants.TALK_BEFORE + "(?:khong|chua|ko|hong)(?: co)? (?:tra|mua|xai|tieu)\\b[^,]*, ?(?:xoa|bo|huy)" + END);
    public static final String DROP_ENTRY = "xóa khoản vừa rồi";
    /** “Tính vào hôm qua”, “nhầm ngày, là hôm qua”, “giờ mới nhớ ghi, trả hôm qua”. */
    public static final Pattern YESTERDAY = Pattern.compile("(?!.*\\d)(?:" + LEAD + "(?:tinh|ghi|lui|de|chuyen) (?:ve|vao|cho|sang|qua) (?:ngay )?(?:hom|bua) qua" + END + "|.*\\b(?:nham ngay|moi (?:nho )?ghi)\\b.*\\b(?:hom|bua) qua\\b.*|.*\\b(?:tu|hoi) (?:hom|bua) qua\\b.*\\bmoi ghi\\b.*)");

    /** “Không để nóc tủ lạnh nữa, ở két sắt rồi”: chỗ đúng nằm sau vế phủ định. Đọc trên câu còn dấu. */
    public static final Pattern NOT_THERE = Pattern.compile("(?iu)(?:.*[ ,])?(?:không|hông|hong|ko|chẳng|đâu có) (?:còn )?(?:để|cất|nằm|ở) [^,]+, ?(?:để |cất |nằm )?(?:ở|trong) (.+?)(?: rồi| cơ| nhé| nha| mới đúng)*");
    public static final String PLACED = "giờ để ở %s";

    private ContextTalkPatterns() {
    }
}
