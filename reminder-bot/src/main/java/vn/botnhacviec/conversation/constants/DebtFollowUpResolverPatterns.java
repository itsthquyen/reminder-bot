package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu DebtFollowUpResolver dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DebtFollowUpResolverPatterns {

    public static final Pattern THE_DEBT = Pattern.compile("(?iu)(?:(?:cái|vụ|à|còn|quay lại)\\s+)*(?:khoản nợ|món nợ|vụ nợ|chuyện nợ)(?:\\s+(?:lúc nãy|hồi nãy|khi nãy|vừa rồi|vừa ghi|đó|này|kia|ấy))*[,\\s]+(?:là\\s+)?");

    // debt
    public static final Pattern CON_NHUNG_AI_NUA = 
            Pattern.compile("(?:con )?(?:nhung )?ai (?:nua |con )?(?:chua tra|no|chua dua|chua gui)(?: minh| toi| tien)*|con (?:nhung )?ai(?: nua)?|(?:tong(?: cong)?|moi nguoi|ho|con)(?: (?:ho|moi nguoi|con|dang|phai))* (?:no|thu)(?: (?:minh|toi|la|tat ca))* (?:bao nhieu|nhieu|nhiu|bn).*");
    public static final Pattern NHAC = Pattern.compile(".*\\bnhac\\b.*");
    public static final Pattern NHAC_MINH_TOI_TUI = 
            Pattern.compile("^(.*\\bnhac\\b(?: (?:minh|toi|tui))?(?: .*?)?) ?\\b(doi|hoi|goi|thu|tra)(?: (?:no|han|ong ay|ba ay|ho|ban ay))?(?: (?:tien|no))?$");
    public static final Pattern DEBT_PATTERN = Pattern.compile(EverydayTextPatterns.AMT);
    public static final Pattern DA_VUA_MOI_NHAN = Pattern.compile("(?:da |vua |moi )?(?:nhan lai|tra them) .*");
    public static final Pattern NHAM_LON_SAI_LUC = Pattern.compile(".*\\b(?:nham|lon|sai|luc nay|hoi nay)\\b.*");
    public static final Pattern VAY_MUON_LAY_THEM = Pattern.compile(".*\\b(?:vay|muon|lay) (?:them|tiep)\\b.*");
    public static final Pattern THEM = Pattern.compile(".*\\bthem\\b.*");
    public static final Pattern TRA_DUA_GUI_CHUYEN = Pattern.compile(".*\\b(?:tra|dua|gui|chuyen|ck|nhan|thu|hoan|thanh toan)\\b.*");
    public static final Pattern CUNG_NUA_CON_THI = Pattern.compile(".*\\b(?:cung|nua|con|thi|ca|muon|vay)\\b.*");
    public static final Pattern TRA_DUA_GUI_CHUYEN_2 = 
            Pattern.compile(".*\\b(?:tra|dua|gui|chuyen|ck|bank|nhan|thu|thanh toan|het no|xong no|chuyen khoan)\\b.*");
    public static final Pattern HET_DU_XONG_ROI = Pattern.compile(".*\\b(?:het|du|xong|roi|goi|rui)\\b.*");
    public static final Pattern CHUA_KHONG_MAI_SE = Pattern.compile(".*\\b(?:chua|khong|mai|se|hua)\\b.*");
    public static final Pattern BAO_NHIEU_NHIU_MAY = Pattern.compile(".*\\b(?:bao nhieu|nhieu|nhiu|may|bn|bnh)\\b.*");
    public static final Pattern MOI_NGUOI_TONG_CONG = Pattern.compile(".*\\b(?:moi nguoi|tong cong)\\b.*");

    private DebtFollowUpResolverPatterns() {
    }

    public static Pattern exactly(String name) {
        return Pattern.compile("(?iu)" + Pattern.quote(name));
    }

    /** “cho Lan” đứng riêng, không dính vào chữ khác. */
    public static Pattern toPerson(String name) {
        return Pattern.compile("(?iuU)(?<!\\p{L})cho " + Pattern.quote(name) + "(?!\\p{L})");
    }
}
