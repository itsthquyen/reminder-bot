package vn.botnhacviec.debt.constants;

import java.util.regex.Pattern;

/** Mẫu câu DebtConversationService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DebtConversationPatterns {

    public static final String GUIDE="Chưa thay đổi sổ nợ. Ví dụ “Tôi nợ Nam 2tr”, “Đã trả Nam 500k” hoặc “Tôi nợ ai?”.";
    public static final String SUBJECT="(?:(?:toi|minh|tui|to|em|t) )?";
    public static final Pattern ACTION=Pattern.compile("^"+SUBJECT+
            "(?:(?:dang |con )?(no)|(?:da |vua )?(vay them)|((?:da |vua |moi )?tra(?: het| not| them)?)(?: no)?)(?: +|$)");
    public static final Pattern QUERY=Pattern.compile(" (?:bao nhieu(?: tien)?|bn|may tien)$");
    public static final String WHO="([\\p{L}][\\p{L} '-]{0,99}?)";
    public static final Pattern OWES=Pattern.compile("^"+WHO+" (?:dang |con )?no (?:toi|minh|tui)(?: (.+))?$");
    public static final Pattern LEND=Pattern.compile("^"+SUBJECT+"(?:da |vua )?cho "+WHO+" (?:muon|vay)( them)? (.+)$");
    public static final Pattern RETURNED=Pattern.compile("^"+WHO+" (?:da |vua |moi )?tra(?: lai| no| them)? (?:toi|minh|tui) (.+)$");
    public static final Pattern PAYMENT_QUERY = Pattern.compile(
            "^(?:(?:xem|tong|thong ke|bao cao|chi tiet|toi|minh|tui|da|tien|so tien|goc) )*"
            +"(tra no|tra no goc|tra goc|thu hoi no|thu hoi duoc|thu no|doi duoc no|nhan lai tien no)"
            +"(?: (?:duoc|het|la|bao nhieu|bao nhiu|may tien|bn|tien|roi|tu ai|cho ai|theo nguoi))*$");

    // incoming
    public static final Pattern NHUNG_AI_DANG_CON = 
            Pattern.compile("(?:nhung )?ai (?:dang |con )?no (?:toi|minh|tui)(?: bao nhieu(?: tien)?)?|so phai thu|tong phai thu");
    /** Tên Minh bỏ dấu giống “mình”; viết hoa và không dấu thì là tên người. */
    public static final String NAME_LIKE_ME = "Minh";
    public static final Pattern PERSON_MINH = Pattern.compile("(?<![\\p{L}])Minh(?![\\p{L}])");
    /** Cùng độ dài để vị trí chữ không đổi. */
    public static final String PERSON_MINH_MASK = "Mjnh";
    public static final Pattern TOI_MINH_TUI_EM = 
            Pattern.compile("(?:toi|minh|tui|em|t) (?:da|vua|moi)|da|vua|moi|ai|toi|tui|t|.*\\b(?:neu|chua|khong|nhac|se|sap|hay|hoac|va|dinh|cho|vay|tra|no)\\b.*");
    public static final Pattern BAO_NHIEU_TIEN_BN = Pattern.compile("bao nhieu(?: tien)?|bn|may tien");
    public static final Pattern HET_NO_NOT = Pattern.compile("het|het no|not");

    // paymentReport
    public static final Pattern TRA_NO_GOC_THU = Pattern.compile(".*\\b(?:tra no|tra goc|thu hoi|thu no|doi duoc no|nhan lai tien no)\\b.*");
    public static final Pattern THANG_NAY_TRUOC_TUAN = 
            Pattern.compile("\\b(?:thang (?:nay|truoc|\\d{1,2}(?:/\\d{4})?)|tuan (?:nay|truoc)|hom (?:nay|qua|kia)|\\d{1,2}/\\d{1,2}(?:/\\d{4})?)\\b");
    public static final Pattern TONG_XEM_BAO_NHIEU = Pattern.compile(".*\\b(?:tong|xem|bao nhieu|bn|bao cao|thong ke|chi tiet|cho ai|tu ai)\\b.*");

    // handle
    public static final Pattern HANDLE_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern DONG_XAC_NHAN_CO = Pattern.compile("dong y|xac nhan|co|ok|(?:u |uh |vang )?da tra roi");
    public static final Pattern TRA_LAI = Pattern.compile("(?iuU).*\\b(?:trả|tra)\\b.*\\blãi\\b.*");
    public static final Pattern TRA_LAI_BOT_THEM = 
            Pattern.compile(".*\\b(?:tra (?:lai |bot |them |cho )?(?:toi|minh|tui|to)|thu hoi no|nhan lai tien no|tat toan)\\b.*");
    public static final Pattern LAI_SUAT_TIEN_CA = Pattern.compile(".*\\b(?:lai suat|tien lai|ca goc|goc va lai|goc lan lai|tra gop|moi thang)\\b.*");
    public static final Pattern DA_VUA_MOI_TRA = Pattern.compile(".*\\b(?:da|vua|moi) tra .*");
    public static final Pattern VAY = Pattern.compile("(?iu)\\bvậy\\b");
    public static final Pattern NO_THIEU_VAY_MUON = Pattern.compile(".*\\b(?:no|thieu|vay|muon)\\b.*");
    public static final Pattern TOI_MINH_TUI_DA = 
            Pattern.compile("^(?:(?:toi|minh|tui) )?(?:(?:da|vua|moi) )?(cho vay them|cho muon them|nhan lai|thu hoi them|thu them no|vay them|muon them|tra bot|tra them) (.+)$");
    public static final Pattern CHO_NHAN_LAI_THU = Pattern.compile("cho .*|nhan lai|thu .*");
    public static final Pattern VAY_MUON_THEM = Pattern.compile(".*(?:vay|muon) them");
    public static final Pattern DA_VUA_MOI_TRA_2 = Pattern.compile(".*\\b(?:da|vua|moi) tra (?:bot|them) .*");
    public static final Pattern VAY_THEM_TRA_DA = Pattern.compile("^(?:vay them|tra them|da tra them) \\d.*");
    public static final Pattern NHAM = Pattern.compile("^(?:a )?nham.*");

    // handleTurn
    public static final Pattern SO_NO_DANH_SACH = 
            Pattern.compile("so no|danh sach no|tong no(?: la)?(?: bao nhieu)?|/no|"+SUBJECT+"(?:dang |con )?no(?: (?:nhung )?ai)?(?: bao nhieu(?: tien)?| bn| may tien)?");
    public static final Pattern NO_TRA_LAI_TOI = Pattern.compile("(?iuU)^.+ (?:nợ|trả|trả lại|trả nợ) (?:tôi|mình|tui)(?: .*)?$");
    public static final Pattern TOI_MINH_TUI_DA_2 = Pattern.compile("^(?:toi |minh |tui |t )?(?:da |vua |moi )tra(?: no)? [a-z ]+$");
    public static final Pattern NOT_HET_ROI_CHUA = Pattern.compile(".*\\b(?:not|het|roi|chua|khong|tien|phi|them|luong|hoa don)\\b.*");
    public static final Pattern TOI_MINH_TUI_DA_3 = Pattern.compile("^(?:toi |minh |tui |t )?(?:da |vua |moi )tra(?: no)? ");
    public static final Pattern THE_VAY_CON_1 = Pattern.compile("(?:(?:the |vay )?con |the ).{1,60}(?: thi sao)?");
    public static final Pattern THI_SAO_NHIEU_VAY = Pattern.compile(" (?:thi sao|nhieu vay|bao nhieu vay)$");
    public static final Pattern THE_VAY_CON_BEN = Pattern.compile("^(?:(?:the |vay )?con (?:ben )?|the )");
    public static final Pattern BAO_NHIEU_AI_LAI = Pattern.compile("bao nhieu|ai|lai|no|hom qua|hom nay|thang nay|thang truoc");
    public static final Pattern TONG_HOP_XEM_CONG = Pattern.compile("(?:tong hop |xem )?(?:cong no|no hai chieu|no va phai thu)");
    public static final Pattern THE_CON_AI_NUA = Pattern.compile("(?:the )?con ai(?: nua)?|(?:toi )?con no ai nua|con ai no toi nua");
    public static final Pattern TRA_THEM_DA_VAY = Pattern.compile("tra them|da tra|vay them|nhan lai|cho vay them");
    public static final Pattern TRA_THEM_DA_NHAN = Pattern.compile("tra them|da tra|nhan lai");
    public static final Pattern NHAN_LAI_CHO_VAY = Pattern.compile("nhan lai|cho vay them");
    public static final Pattern CONG_THEM_NUA = Pattern.compile("(?:cong |them |them nua )\\d+.*");
    public static final Pattern NHAM_2 = Pattern.compile("(?:a )?nham,? [0-9].*");
    public static final Pattern NHAM_3 = Pattern.compile("nham,? ");
    public static final Pattern CON_BAO_NHIEU_TIEN = Pattern.compile("con bao nhieu(?: tien)?|con no bao nhieu|con lai bao nhieu");
    public static final Pattern LICH_SU_TRA_NO = Pattern.compile("lich su (?:(?:tra )?no|phai thu)(?: .*)?");
    public static final Pattern LICH_SU_TRA_NO_2 = Pattern.compile("^lich su (?:(?:tra )?no|phai thu) *");
    public static final Pattern DONG_XAC_NHAN_CO_2 = Pattern.compile("dong y|xac nhan|co|ok");
    public static final Pattern UH_VANG_DA_TRA = Pattern.compile("(?:u |uh |vang )?da tra roi");
    public static final Pattern THOI_HOAN_TAC_HUY = Pattern.compile("(?:thoi )?(?:hoan tac|huy lan tra vua roi)(?: lan tra vua roi)?");
    public static final Pattern NHAM_LUC_NAY_DA = Pattern.compile("(?:a )?nham,? (?:luc nay )?(?:da )?tra .*");
    public static final Pattern CO_THOI = Pattern.compile(" (co|thoi)$");
    public static final Pattern TRA = Pattern.compile("^.*?tra ");
    public static final Pattern TRA_LAI_TOI_MINH = Pattern.compile(".+ tra (?:lai )?(?:toi|minh|tui) .*");
    public static final Pattern TRA_LAI_TOI_MINH_2 = Pattern.compile("(?iuU).*\\btrả (?:lại )?(?:tôi|mình|tui) .*");
    public static final Pattern TOI_MINH_TRA = Pattern.compile("(?iuU)^(?:(?:tôi|mình) )?trà .*");
    public static final Pattern TIEN_PHI_LUONG_HOA = Pattern.compile("^(?:tien |phi |luong |hoa don |xe |taxi |khach san |nha |dien |nuoc ).*");
    public static final Pattern CHUA_KHONG_SE_DU = Pattern.compile(".*\\b(chua|khong|se|du kien|neu|nhac|bao nhieu|gan|khoang|hon)\\b.*");
    public static final Pattern HET_NOT = Pattern.compile(".* (het|not)");
    public static final Pattern DA_VUA_MOI = Pattern.compile("^(da|vua|moi) .*");
    public static final Pattern HANDLE_TURN_PATTERN = Pattern.compile("[\\p{L}]+(?:[ '-][\\p{L}]+)*");
    public static final Pattern AI_VA_THEM_HAY = Pattern.compile(".*\\b(ai|va|them|hay|la|phai|tra|duoc)\\b.*");

    private DebtConversationPatterns() {
    }
}
