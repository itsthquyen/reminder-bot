package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu TopicFollowUpResolver dùng để nhận ý. Biên dịch sẵn một lần. */
public final class TopicFollowUpResolverPatterns {

    // topic
    public static final Pattern THE_CON_VAY_CA = 
            Pattern.compile("^(?:a )?(?:(?:the con|vay con|con ca|con|the|vay|va|rieng|chi|tinh|trong do|gom ca) )?(.+?)(?: (?:thi sao|thi bao nhieu|thi|the nao|sao nhi|sao|nhieu|nhiu|bao nhieu|het may|het bao nhieu|nua|thoi|nhi|co gi khong|co gi|roi|tong bao nhieu))*$");
    public static final Pattern THANG_TUAN_NAM_VUA = Pattern.compile(".*\\b(?:thang|tuan|nam) (?:vua )?roi\\b.*");
    public static final Pattern HOM_NAY_QUA_KIA = 
            Pattern.compile("hom (?:nay|qua|kia)|tuan (?:nay|truoc|sau|toi)|thang (?:nay|truoc|sau|\\d{1,2})|(?:ngay )?mai|mot|ngay (?:kia|mot)|cuoi tuan|(?:thu |t)(?:[2-7]|hai|ba|tu|nam|sau|bay)|chu nhat|cn|(?:sang|trua|chieu|toi)(?: nay| mai)?|\\d{1,2}/\\d{1,2}|ngay \\d{1,2}");
    public static final Pattern HOM_TUAN_NAY_TRUOC = Pattern.compile("hom.*|tuan (?:nay|truoc)|thang (?:nay|truoc|\\d+)|\\d.*");
    public static final Pattern LON_NHAT_TON_TO = Pattern.compile(".*\\b(?:lon nhat|ton nhat|to nhat|nhieu nhat|dat nhat|cao nhat)\\b.*");
    public static final Pattern HOM_TUAN_THANG_THG = Pattern.compile(".*\\b(?:hom|tuan|thang|thg|t\\d{1,2}|ngay|bua|nam)\\b.*");
    public static final Pattern LIET_KE_CHI_TIET = 
            Pattern.compile("(?:liet ke|ke|chi tiet|cu the|xem)(?: ra| tung khoan| chi tiet| cu the| xem| di| tung cai)*|(?:gom|co)(?: nhung)?(?: khoan)? (?:gi|nao)|tung khoan(?: di| xem)?");
    public static final Pattern RIENG_CHI = Pattern.compile("(?:rieng|chi) .+");
    public static final Pattern HOM_TUAN_THANG_NGAY = Pattern.compile(".*\\b(?:hom|tuan|thang|ngay|bua|nam)\\b.*");
    public static final Pattern DO_XE = Pattern.compile("\\b(?:do|xe)\\b");
    public static final Pattern SANG_TRUA_CHIEU_TOI = Pattern.compile("^(sang|trua|chieu|toi)(?: (?:nay|mai))?$");
    public static final Pattern SANG_TRUA_CHIEU_TOI_2 = Pattern.compile("sang|trua|chieu|toi");
    public static final Pattern DO_DAY_TRONG = Pattern.compile("^(.+?) (?:o do|o day|trong do|o day|do|day)$|^(?:do|day|trong do|o day) (.+)$");
    public static final Pattern TRONG_TAI_NGOAI = Pattern.compile(FollowUpTextPatterns.F + "^(?:ở|trong|tại|ngoài) ");
    public static final Pattern TOPIC_PATTERN_1_30 = Pattern.compile("(?U)\\p{Lu}[\\p{L} ]{1,30}");
    public static final Pattern TIN_THE_THAO_BONG = 
            Pattern.compile("(?:tin )?(?:the thao|bong da|kinh te|kinh doanh|the gioi|phap luat|giai tri|cong nghe|suc khoe|giao duc|thoi su).*");
    public static final Pattern CO_GI = Pattern.compile(FollowUpTextPatterns.F + " có gì.*");
    public static final Pattern TIN = Pattern.compile(FollowUpTextPatterns.F + "^tin ");
    public static final Pattern TOPIC_PATTERN = Pattern.compile(EverydayTextPatterns.AMT);
    public static final Pattern CON_BAO_NHIEU_NHIU = Pattern.compile(".*\\bcon\\b.*\\b(?:bao nhieu|nhieu|nhiu|bn)\\b.*");
    public static final Pattern CON_XAI_TIEU_DA = 
            Pattern.compile("(?:con|xai|tieu|da tieu|da xai|chi)?(?: lai| duoc tieu| duoc xai| duoc)?(?: het)? ?(?:bao nhieu|nhieu|nhiu|may|bn)(?: nua| roi)*");
    public static final Pattern THOI_TAT_BO_HUY = Pattern.compile("(?:thoi )?(?:tat|bo|huy|dung)(?: di| ban tin| no di)*");
    public static final Pattern SOM_TRE_MUON_LUI = Pattern.compile(".*\\b(?:som|tre|muon|lui)\\b.*");

    // accent
    public static final Pattern NGAY = Pattern.compile("^ngay (\\d+)$");
    public static final Pattern THU = Pattern.compile("^(?:thu |t)(\\S+)$");
    public static final Pattern CHU_NHAT_CN = Pattern.compile("^(?:chu nhat|cn)$");
    public static final Pattern CUOI_TUAN = Pattern.compile("^cuoi tuan$");
    public static final Pattern MOT_NGAY_KIA = Pattern.compile("^(?:mot|ngay mot|ngay kia)$");
    public static final Pattern NGAY_MAI = Pattern.compile("^(?:ngay )?mai$");
    public static final Pattern THANG = Pattern.compile("^thang (\\d+)$");
    public static final Pattern THANG_TRUOC = Pattern.compile("^thang truoc$");
    public static final Pattern THANG_NAY = Pattern.compile("^thang nay$");
    public static final Pattern TUAN_SAU_TOI = Pattern.compile("^tuan (?:sau|toi)$");
    public static final Pattern TUAN_TRUOC = Pattern.compile("^tuan truoc$");
    public static final Pattern TUAN_NAY = Pattern.compile("^tuan nay$");
    public static final Pattern HOM_KIA = Pattern.compile("^hom kia$");
    public static final Pattern HOM_QUA = Pattern.compile("^hom qua$");
    public static final Pattern HOM_NAY = Pattern.compile("^hom nay$");

    // range
    public static final Pattern HOM_NAY_2 = Pattern.compile("hom nay");
    public static final Pattern NGAY_MAI_2 = Pattern.compile("(?:ngay )?mai");
    public static final Pattern MOT_NGAY_KIA_2 = Pattern.compile("mot|ngay (?:kia|mot)");
    public static final Pattern TUAN_SAU_TOI_2 = Pattern.compile("tuan (?:sau|toi)");

    private TopicFollowUpResolverPatterns() {
    }

    /** Hỏi lại đúng khoảng thời gian đang xem. {@code when} đã bỏ dấu. */
    public static Pattern sameTime(String when) {
        return Pattern.compile("(?:(?:con|the|vay) )?" + Pattern.quote(when) + "(?: thi sao| nua)?");
    }
}
