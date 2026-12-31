package vn.botnhacviec.usualentry.constants;

import java.util.regex.Pattern;

/** Câu hỏi khoản quen và câu nhờ ghi lại như hôm trước, viết trên câu đã bỏ dấu. */
public final class UsualEntryPatterns {

    private static final String ME = "(?:(?:minh|toi|em|tui|to) )?";
    private static final String SOME = "(?:(?:cac|nhung|may|danh sach|het|tat ca)(?: cac)? )?";
    /** “Như”, “y như”, “giống hệt”: nói về cách ghi, không phải nói khoản đó là của ngày nào. */
    private static final String SAME = "(?:y|y nhu|y het|y chang|giong|giong nhu|giong het|giong y|nhu|het nhu|nhu la)";
    private static final String EVERY = "(?:moi (?:hom|khi|ngay|bua|lan)|thuong le|binh thuong|thuong ngay|thuong khi)";
    private static final String END = "(?: (?:di|luon|nua|cho hom nay|cho minh|cho toi))*$";

    public static final Pattern LIST = Pattern.compile("^(?:/nhanh|(?:xem |hien |mo |cho xem |cho minh xem )?" + SOME + "(?:khoan|mon|nut)(?: chi)? " + ME
            + "(?:quen|quen thuoc|ghi nhanh|(?:hay|thuong|van hay) (?:ghi|mua|chi|tieu|an|uong|dung)(?: nhat)?)"
            + "|ghi nhanh|(?:hom nay )?" + ME + "(?:ghi|luu|chi|tieu|nhap)(?: lai)? " + "(?:" + SAME + " )?" + EVERY
            + "|hom nay (?:van )?" + SAME + " " + EVERY + ")" + END);

    public static final Pattern YESTERDAY = Pattern.compile("^(?:"
            + "(?:hom nay )?" + ME + "(?:ghi|luu|chi|tieu|nhap|an|an uong|mua)(?: lai)? " + SAME + "(?: (?:cua|luc|ngay))? hom qua"
            + "|hom nay (?:van )?" + SAME + " hom qua"
            + "|(?:ghi|luu|nhap|them|dien) lai " + SOME + "(?:khoan|mon|thu)(?: chi| tieu| mua| an)?(?: cua)? hom qua"
            + "|(?:lap|chep|copy|lam|sao chep)(?: lai)? " + SOME + "(?:(?:khoan|mon|thu)(?: chi| tieu| mua| an)? )?(?:cua )?(?:" + SAME + " )?hom qua)" + END);

    private static final String BUTTONS = "(?:cac )?(?:nut|ban phim)(?: ghi)? (?:khoan quen|ghi nhanh|quen)";
    public static final Pattern BUTTONS_ON = Pattern.compile("^(?:bat|mo|hien|them|cho lai)(?: lai)? " + BUTTONS + END);
    public static final Pattern BUTTONS_OFF = Pattern.compile("^(?:tat|bo|an|xoa|go|dung hien|khong can) " + BUTTONS + END);

    private UsualEntryPatterns() {
    }
}
