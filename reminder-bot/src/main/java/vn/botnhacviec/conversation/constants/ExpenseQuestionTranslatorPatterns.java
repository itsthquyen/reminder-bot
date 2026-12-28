package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseQuestionTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseQuestionTranslatorPatterns {

    // questions
    public static final Pattern NHAC_GHI_CHU_LUU = Pattern.compile(".*\\b(?:nhac|ghi chu|luu)\\b.*");
    public static final Pattern CON_DUOC_TIEU_XAI = Pattern.compile(".*\\b(?:con duoc|duoc) (?:tieu|xai|chi)\\b.*");
    public static final Pattern CON_LAI_BAO_NHIEU = 
            Pattern.compile(".*\\bcon(?: lai)? (?:bao nhieu|nhieu|bn)\\b.*\\bngan sach\\b.*|.*\\bngan sach\\b.*\\bcon\\b.*");
    public static final Pattern QUA_TAY_VUNG_TIEU = Pattern.compile(".*\\b(?:qua tay|vung tay|tieu nhieu qua|chi tieu (?:co )?on|tieu hoang)\\b.*");
    public static final Pattern KHONG_CHUA_KO = Pattern.compile(".*\\b(?:khong|chua|k|ko)$");
    public static final Pattern TONG_CHI_CA_CHUYEN = 
            Pattern.compile("tong(?: chi)?(?: ca)? chuyen(?: nay| di| di nay)?|(?:ca )?chuyen(?: di)? nay (?:het|ton|tieu)? ?" + EverydayTextPatterns.HOW_MUCH);
    public static final Pattern CAC_MAY_NHUNG_CHUYEN = 
            Pattern.compile("(?:cac |may |nhung )?chuyen (?:di )?(?:truoc|cu|da di|truoc day)(?: cua (?:minh|toi))?|(?:xem )?(?:cac|may) chuyen(?: di)?(?: cua (?:minh|toi))?");
    public static final Pattern VI_NAO_CAI_CON = 
            Pattern.compile("(?:vi nao|cai vi nao) (?:con )?(?:nhieu|it).*|(?:minh|toi) co (?:bao nhieu|may|nhung) vi(?: nao)?|(?:tong )?tien trong (?:cac |tat ca )?vi(?: .*)?");
    public static final Pattern NHUNG_AI_VAN_CON = 
            Pattern.compile("(?:nhung )?ai (?:van |con )?chua tra(?: tien| no)?(?: cho)? (?:minh|toi|tui)|(?:nhung )?ai (?:dang |con )?(?:thieu|no) (?:tien )?(?:minh|toi|tui)");
    public static final Pattern NO_NAN_CONG_TINH = 
            Pattern.compile("(?:no nan|cong no|tinh hinh no)(?: .*)?|(?:minh|toi) no hay (?:duoc|bi) no.*|(?:tong )?no hai chieu");
    public static final Pattern KHOAN_CAI_MON_NO = 
            Pattern.compile("(?:khoan|cai|mon) no (?:kia|do|ay|nay|hoi nay|luc nay|vua roi)(?: con)?(?: lai)? " + EverydayTextPatterns.HOW_MUCH);
    public static final Pattern THE_VAY_CON_HOM = 
            Pattern.compile("(?:the |vay |con )?(?:hom nay|hom qua|hom kia|nay|tuan nay|tuan truoc|thang nay|thang truoc) (?:la |het |tong )?bao nhieu(?: tien| roi)*");
    public static final Pattern KHOAN_MUC_CAI_THU = 
            Pattern.compile(".*\\b(?:khoan|muc|cai|thu) (?:nao|gi|chi)?.*\\b(?:lon nhat|nhieu nhat|ngon nhat|ton nhat|dat nhat|cao nhat|nhieu tien nhat)\\b.*|.*\\b(?:tieu|chi|ton|xai) (?:nhieu nhat|nhieu tien nhat) (?:vao|cho|o)?.*");
    public static final Pattern TRUNG_BINH_QUAN_TIEU = Pattern.compile(".*\\b(?:trung binh|binh quan)\\b.*\\b(?:tieu|chi|xai|ngay)\\b.*");
    public static final Pattern CHI_TIEU_THANG_NAY = 
            Pattern.compile("(?:chi tieu |tieu |chi )?thang nay (?:chi |tieu |so |co )*(?:so )?voi thang truoc.*|so (?:sanh )?(?:chi tieu )?thang nay (?:voi|va) thang truoc.*");
    public static final Pattern CHO_MINH_TOI_XEM = 
            Pattern.compile("(?:cho (?:minh |toi )?)?(?:xem )?(?:bao cao|tong ket|thong ke|tong hop)(?: chi tieu| thu chi)? (?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|thang \\d{1,2})(?: di)?");
    public static final Pattern CHO_MINH_TOI_XEM_2 = 
            Pattern.compile("(?:cho (?:minh |toi )?)?(?:xem|liet ke|ke|cho xem) (?:lai )?(?:cac |nhung |tat ca |het )?(?:khoan|chi tieu|giao dich|mon)(?: chi| thu| tieu| chi tieu)? .*");
    public static final Pattern HOM_NAY_QUA_KIA = 
            Pattern.compile("(?:hom nay|hom qua|hom kia|tuan nay|tuan truoc|nay) " + EverydayTextPatterns.ME + "?(?:da )?(?:tieu|chi|mua|xai) (?:nhung )?gi(?: roi)?");
    public static final Pattern DOT_XAI_TIEU_NUONG = 
            Pattern.compile("^.*\\b(?:dot|xai|tieu|nuong|bay|chi)(?: het| mat| ton)* " + EverydayTextPatterns.HOW_MUCH + "$");
    public static final Pattern THU_KIEM_LUONG_NO = 
            Pattern.compile(".*\\b(?:thu|kiem|luong|no|vi|an uong|xang|dien|nha|so voi|neu|gia su|moi ngay)\\b.*");

    private ExpenseQuestionTranslatorPatterns() {
    }

    /** Hỏi số dư của một ví. {@code wallet} đã bỏ dấu. */
    public static Pattern walletBalance(String wallet) {
        return Pattern.compile("(?:vi )?" + Pattern.quote(wallet) + " con(?: lai)? " + EverydayTextPatterns.HOW_MUCH + "|(?:con|the|vay) (?:vi )?" + Pattern.quote(wallet) + "(?: thi sao| sao| the nao)?");
    }
}
