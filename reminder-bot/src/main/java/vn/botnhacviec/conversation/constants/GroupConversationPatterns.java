package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu GroupConversationService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class GroupConversationPatterns {

    // ------------------------------------------------------------------ nói thường trong nhóm

    public static final Pattern CALL = Pattern.compile("(?iuU)^\\s*(?:bot|ad) ?(?:ơi|oi|,|:) ?");
    public static final Pattern ASSIGN = Pattern.compile("(?iuU)^[\\s,:]*(?:(?:nhờ|hãy|giúp mình) )?(?:giao việc|giao|phân công|phân việc|phân)(?: cho)?(?=\\s)");
    public static final String TASK = "(?:viec |task |cong viec )?";

    // speak
    public static final Pattern NHE_NHA_VAY_THE = Pattern.compile("(?iuU)(?: (?:nhé|nha|nhe|ạ|vậy|thế|nhỉ|với|giúp mình|giùm mình|hộ mình|bot))+$");
    public static final Pattern SPEAK_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern NHO_HAY_GIUP_MINH = 
            Pattern.compile("^(?:nho |hay |giup minh )?(?:giao viec|giao|phan cong|phan viec|phan)(?: cho)? (?:minh|toi|tui|em)\\b.*");
    public static final Pattern NHE_NHA_GIUP_MINH = Pattern.compile("(?iuU)(?<=\\s)(?:nhé|nha|nhe|ạ|giúp mình|giùm mình)(?=[\\s.!]*$)");
    public static final Pattern MINH_TOI_TUI_EM = Pattern.compile("(?iuU)\\G\\s+(?:mình|tôi|tui|em)(?=\\s)");
    public static final Pattern LAM_DUOC_GI_GIUP = 
            Pattern.compile(".*\\b(?:lam duoc gi|giup (?:duoc )?gi|huong dan|help|cach dung|dung the nao)\\b.*|");
    public static final Pattern LINK_WEB_TRINH_DUYET = Pattern.compile(".*\\b(?:link|web|trinh duyet)\\b.*");
    public static final Pattern DA_LAM_XONG_CHUA = 
            Pattern.compile("^" + TASK + "(.*?) ?(?:da )?(?:lam )?(?:xong chua|xong het chua|toi dau|den dau|the nao|sao roi|ra sao)(?: roi)?$");
    public static final Pattern TIEN_DO_NHOM_MOI = Pattern.compile("(?:.*\\b)?(?:tien do|nhom|moi nguoi|ca nhom|cac viec|cong viec)?");
    public static final Pattern TIEN_DO_AI_DANG = 
            Pattern.compile(".*\\b(?:tien do|ai (?:dang )?(?:lam|phu trach) (?:gi|viec gi|nhung gi)|danh sach viec|cac viec|viec cua nhom)\\b.*|.*\\b(?:con|co) (?:nhung )?viec (?:gi|nao)\\b.*|.*\\bviec nao\\b.*\\b(?:tre|chua xong|con)\\b.*");
    public static final Pattern AI_DANG_LAM_PHU = Pattern.compile("^ai (?:dang )?(?:lam|phu trach|nhan) (.+)$");
    public static final Pattern CHUA_KHONG_DUNG_KHOAN = Pattern.compile(".*\\b(?:chua|khong|dung|khoan)\\b.*");
    public static final Pattern DOI_LUI_CHUYEN_GIA = 
            Pattern.compile("^(?:doi|lui|chuyen|gia han|hoan)(?: han| deadline)?(?: cua| cho)? ?" + TASK + "(?:#?(\\d{1,9})|(.*?)) ?\\b(?:sang|qua|toi|den|thanh|lai|them den) (.+)$");
    public static final Pattern VIEC_NO_CAI_DO = Pattern.compile("|viec|no|cai do|viec do|viec nay|han|deadline");
    public static final Pattern MINH_TOI_TUI_EM_2 = 
            Pattern.compile("^(?:(?:minh|toi|tui|em) )?(?:da |vua )?(?:lam |hoan thanh )?(?:xong|hoan thanh) " + TASK + "(?:#?(\\d{1,9})|(.+?))(?: roi)?$|^" + TASK + "(?:#?(\\d{1,9})|(.+?)) (?:da )?(?:lam )?(?:xong|hoan thanh)(?: roi)?$");
    public static final Pattern MINH_TOI_TUI_EM_3 = Pattern.compile("^(?:minh|toi|tui|em) ");
    public static final Pattern HUY_BO_XOA_DI = Pattern.compile("^(?:huy|bo|xoa) " + TASK + "(?:#?(\\d{1,9})|(.+?))(?: di)?$");

    // matching
    public static final Pattern CAI_VIEC_TASK_PHAN = Pattern.compile("^(?:cai|viec|task|phan) ");

    // change
    public static final Pattern CHANGE_PATTERN = Pattern.compile("\\d{1,9}");

    private GroupConversationPatterns() {
    }
}
