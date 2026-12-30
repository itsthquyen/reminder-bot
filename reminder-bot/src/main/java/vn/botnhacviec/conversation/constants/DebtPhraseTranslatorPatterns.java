package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu DebtPhraseTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DebtPhraseTranslatorPatterns {

    public static final String NAME = "((?:(?:thang|con|chi|anh|co|chu|bac|ba|ong|em|mu|quan|me|bo|sep|ban|vo|chong) )?(?:(?:co|chu|bac|ba|ong|chi|anh) )?[a-z]+(?: [a-z]+)??)";
    public static final Pattern PEOPLE = Pattern.compile("^(?:\\p{L}+(?: \\p{L}+)?)(?:(?:, ?| và | với | cùng | )(?:\\p{L}+(?: \\p{L}+)?))*$");

    // person
    public static final Pattern THANG_CON_MU_ONG = Pattern.compile(EverydayTextPatterns.F + "^(?:thằng|con|mụ|ông|tạm|cho|của) (?=\\p{L})");

    // debts
    public static final Pattern HOI_VAY_MUON_DINH = Pattern.compile(".*\\b(?:hoi vay|hoi muon|dinh|se|chua|khong|neu|tra gop|lai suat)\\b.*");
    public static final Pattern VUA_DA_MOI_CHO = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:vua |da |moi )?cho " + NAME + " (?:vay|muon)(?: tam| them)? " + EverydayTextPatterns.AMT + "(?: tien .*|( (?:hom qua|hom kia|\\d{1,2}/\\d{1,2})))?$");
    public static final Pattern CON_DANG_THIEU_NO = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")(?:con |dang )?(?:thieu|no) (?:tien )?" + NAME + " " + EverydayTextPatterns.AMT + "(?: tien .*)?$");
    public static final Pattern VUA_MOI_DA_VAY = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:vua |moi |da )?(?:vay|muon)(?: tam)?(?: cua| tien)? " + NAME + " " + EverydayTextPatterns.AMT + "$");
    public static final Pattern THEM_TAM_TIEN_TOI = Pattern.compile("them|tam|tien|toi|minh|cua");
    public static final Pattern DANG_CON_VUA_MOI = 
            Pattern.compile("^" + NAME + " (?:dang |con |vua |moi )?(?:thieu|muon|vay)(?: them)? (?:tien )?(?:cua )?(?:toi|minh|tui) " + EverydayTextPatterns.AMT + "(?: tien .*)?$|^" + NAME + " (?:muon|vay) them " + EverydayTextPatterns.AMT + "$");
    public static final Pattern CUNG_VAY_MUON_MINH = 
            Pattern.compile("^" + NAME + " cung (?:vay|muon)(?: (?:minh|toi|tui))? " + EverydayTextPatterns.AMT + "$");
    public static final Pattern DA_VUA_MOI_TRA = 
            Pattern.compile("^" + NAME + " (?:da |vua |moi )?(?:tra|dua|gui|chuyen|ck|chuyen khoan|thanh toan)(?: bot| truoc| lai)?(?: (?:cho )?(?:minh|toi|tui))? " + EverydayTextPatterns.AMT + "(?: roi)?$");
    public static final Pattern LAI = Pattern.compile("(?U).*\\blãi\\b.*");
    public static final Pattern DA_TRA_CHO = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:da )?tra (?:cho )?" + NAME + " " + EverydayTextPatterns.AMT + "$");
    /** Trà sữa, trà đá: món uống, không phải trả tiền ai. */
    private static final String TEA = " (?:sua|da|dao|chanh|tac|xanh|den|o long|gung|sen|vai|tranh|mat ong|thao moc|hoa cuc)\\b";
    public static final Pattern TRA_VOI_VA_ROI = 
            Pattern.compile(".*\\btra(?!" + TEA + ") [a-z ]+ " + EverydayTextPatterns.AMT + " (?:voi|va|,|roi) (?:tra )?[a-z ]+ " + EverydayTextPatterns.AMT + "$");
    public static final Pattern TRA_UNG_DONG_MUA = 
            Pattern.compile("^" + NAME + " (?:tra|ung|dong|mua)(?: tien)? (?:ho|giup|gium|dum) (?:toi|minh|tui)(?: tien)?(?: .+?)? " + EverydayTextPatterns.AMT + "$");

    // debtWithoutAmount
    public static final Pattern TRA_XOA_NO_BO = Pattern.compile(".*\\b(?:tra|xoa no|bo no)\\b.*");
    public static final Pattern CHUA_KHONG_SE_DINH = Pattern.compile(".*\\b(?:chua|khong|se|dinh|ai|bao nhieu)\\b.*");
    public static final Pattern DA_VUA_TRA_HET = Pattern.compile("(?:" + EverydayTextPatterns.ME + ")?(?:da |vua )?tra (?:het|xong)(?: no)?(?: roi)?");
    public static final Pattern DA_TRA_HET_XONG = 
            Pattern.compile("^" + NAME + " (?:da )?tra (?:het|xong|du)(?: no| tien)?(?: (?:cho )?(?:toi|minh|tui))?(?: roi)?$");
    public static final Pattern DA_VUA_MOI_TRA_2 = 
            Pattern.compile("^" + NAME + " (?:da |vua |moi )?tra(?: (?:toi|minh|tui))?(?: duoc)?(?: mot| 1)? nua(?: so no| tien| so tien)?(?: roi)?$");
    public static final Pattern DA_VUA_MOI_TRA_3 = 
            Pattern.compile("^" + NAME + " (?:da |vua |moi )?tra(?: tien| no)?(?: (?:cho )?(?:toi|minh|tui))? roi$");
    public static final Pattern DA_VUA_TRA_HET_2 = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:da |vua )?tra (?:het|xong)(?: no)?(?: cho)? " + NAME + "(?: roi)?$");
    public static final Pattern ROI = Pattern.compile(EverydayTextPatterns.F + " rồi$");
    public static final Pattern DA_VUA_TRA_CHO = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:da |vua )?tra (?:cho )?" + NAME + " (?:duoc )?(?:mot )?nua(?: so no)?(?: roi)?$");
    public static final Pattern XOA_BO_THA_HET = Pattern.compile("^(?:xoa|bo|tha)(?: het)? no (?:cho |cua )?" + NAME + "$");

    // splits
    public static final Pattern VUA_DA_UNG_TRA = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:vua |da )?(?:ung|tra ho|mua ho|dong ho|tra giup)(?: tien)?(?: .+?)? cho " + NAME + " " + EverydayTextPatterns.AMT + "$");
    public static final Pattern TOI_MINH_TUI_VUA = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:(?:tôi|mình|tui|t) )?(?:vừa |đã )?(?:trả hộ|trả giúp|mua hộ|ứng cho) ((?-i:\\p{Lu})\\p{L}*)(?: [^\\d]+)? (\\d\\S*)$");
    public static final Pattern CHIA_SHARE_CON_LAI = Pattern.compile(".*\\b(?:chia|share|con lai (?:minh|toi)|cung chia)\\b.*");
    public static final Pattern CHIA_TAY_TINH_CA = Pattern.compile(".*\\b(?:chia tay|tinh ca (?:toi|minh)|ca toi|ca minh)\\b.*");
    public static final Pattern TOI_TRA_CHIA_DEU = Pattern.compile("^toi tra .* chia deu toi.*");
    public static final Pattern AMOUNT = Pattern.compile(EverydayTextPatterns.AMT);
    public static final Pattern TRA_CHI_THANH_TOAN = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:tra|chi|thanh toan) " + EverydayTextPatterns.AMT + "(?: (.+?))?, ?" + NAME + " " + EverydayTextPatterns.AMT + ",? con lai (?:minh|toi|tui)$");
    public static final Pattern CHIA_SHARE_DEU_DOI = 
            Pattern.compile(EverydayTextPatterns.F + "\\b(?:chia|share)\\b(?: đều| đôi)?(?: (?:cho|ra|làm))?(?: (\\d{1,2})(?: người| phần)?)?(?: (?:với|cho|cùng|gồm))?(.*)$");
    public static final Pattern NHE_NHA_DI = Pattern.compile(EverydayTextPatterns.F + "\\b(?:nhé|nha|đi)\\b");
    public static final Pattern SHARE_TIEN_VOI_CUNG = Pattern.compile(EverydayTextPatterns.F + "^share (?:tiền )?(.+?) \\S*\\d\\S* (?:với|cùng) (.+)$");
    public static final Pattern MINH_TOI_TUI_VUA = 
            Pattern.compile(EverydayTextPatterns.F + "\\b(?:mình|tôi|tui|t) (?:vừa |đã )?(?:trả|thanh toán|chi)\\b|^(?:trả|chi) |\\b(?:hết|tiền)\\b|,");
    public static final Pattern VA_VOI_CUNG = Pattern.compile(".*(?:,| và | với | cùng ).*");
    public static final Pattern MINH_TOI_TUI = Pattern.compile("(?:\\p{Lu}\\p{L}*|mình|tôi|tui)(?: (?:\\p{Lu}\\p{L}*|mình|tôi|tui))+");
    public static final Pattern VA_VOI_CUNG_2 = Pattern.compile(EverydayTextPatterns.F + ", ?| và | với | cùng ");
    public static final Pattern MINH_TOI_TUI_TO = Pattern.compile(EverydayTextPatterns.F + "mình|tôi|tui|t|tớ");

    public static final Pattern MINH_OWES_ME = Pattern.compile("^Minh (?:đang |còn |đã |vừa |mới )?(?:nợ|thiếu|mượn|vay|trả)(?: lại)? (?:mình|tôi|tui) .*");

    private DebtPhraseTranslatorPatterns() {
    }
}
