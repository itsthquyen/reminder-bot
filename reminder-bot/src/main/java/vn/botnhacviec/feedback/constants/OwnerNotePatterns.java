package vn.botnhacviec.feedback.constants;

import java.util.regex.Pattern;

/** Câu góp ý, báo lỗi gửi tới người làm bot, viết trên câu đã bỏ dấu. */
public final class OwnerNotePatterns {

    private static final String ME = "(?:(?:minh|toi|em|tui|to) )?(?:(?:muon|xin|co|can) )?(?:gui )?";
    private static final String WHAT = "(gop y|phan hoi|feedback|de xuat|bao loi|bao bug)(?: (?:nho|chut|xiu|ti))*";
    private static final String OWNER = "(?:bot|chu bot|nguoi lam bot|nguoi lam ra bot|nha phat trien|admin|quan tri|quan tri vien)";
    private static final String TO = "(?: (?:cho|voi|toi|den))?";

    /** “Góp ý: …”, “báo lỗi cho chủ bot: …”. Có dấu hai chấm hoặc gạch ngang thì phần sau là lời nhắn. */
    public static final Pattern WITH_MARK = Pattern.compile("^" + ME + WHAT + "(?:" + TO + " " + OWNER + ")? ?[:–—-] ?(.+)$");
    /** “Góp ý cho bot là …”: không có dấu thì phải gọi tên người nhận. */
    public static final Pattern TO_BOT = Pattern.compile("^" + ME + WHAT + TO + " " + OWNER + "(?: (?:la|rang|ve))?,? (.+)$");
    public static final Pattern EMPTY = Pattern.compile("^" + ME + WHAT + "(?:" + TO + " " + OWNER + ")?(?: (?:thi|duoc khong|o dau|lam sao|the nao|kieu gi))*$");
    /** “Nhắn chủ bot là …”, “báo với người làm bot …”. */
    public static final Pattern TELL = Pattern.compile("^(?:nhan|bao|noi|gui|chuyen)(?: loi)?(?: (?:giup|ho|dum|gium))*(?: (?:minh|toi))?" + TO + " (?:chu bot|nguoi lam bot|admin|nha phat trien)"
            + "(?: (?:la|rang|biet|giup minh|gium minh))*[ ,:]+(.+)$");
    public static final Pattern BUG = Pattern.compile("^(?:bao loi|bao bug)$");
    public static final Pattern LIST = Pattern.compile("^(?:xem|cac|nhung|danh sach|co)(?: cac| nhung)? (?:gop y|phan hoi|loi nhan)(?: (?:moi|gan day|nao khong|gi khong|nao moi khong|cua moi nguoi|cua nguoi dung))*$");
    public static final Pattern NEVER_MIND = Pattern.compile("^(?:thoi|huy|khong|bo qua|khoi|de sau)(?: (?:nhe|khoi|bo|di|nua|can))*$");

    private OwnerNotePatterns() {
    }
}
