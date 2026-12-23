package vn.botnhacviec.debt.constants;

import java.util.regex.Pattern;

/** Mẫu câu DebtLanguage dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DebtLanguagePatterns {

    public static final String SELF = "(?:toi|minh|tui|to|em|t)";
    public static final String ME = "(?:"+SELF+" )?";
    public static final String DONE = "(?:(?:da|vua|moi|vua moi|moi vua|co) )?";
    public static final String NAME = "(?<who>[a-z]+(?:[ '-][a-z]+){0,6}?)";
    public static final String LOAN = "(?:vay|muon|vay muon)(?: tien)?(?: them)?";
    public static final String RETURN = "(?:(?:gui|chuyen|chuyen khoan|ck|dua) )?tra(?: lai| bot| truoc| them| mot phan| dan| not)?(?: no)?";
    public static final String AMT = "(?<sum>\\d[\\d.,]*(?: *(?:k|tr|trieu|ngan|nghin|d|dong|vnd|₫))?)";
    public static final String HOW = "(?:bao nhieu(?: tien)?|bao nhiu|nhieu|bn|bnh|bnhiu|may dong|may tien)(?: nua)?(?: roi| vay| nhi| the| ta| z)?";
    public static final Pattern BLOCKED_NAME = Pattern.compile("\\b(?:co the|cho|no|tra|vay|muon|them|bot|het|not|lai|cua|tu|tien|ai|bao nhieu|chua|khong|va|voi|hoac|giup|dum|gium|ho|xin|hoi|hen|se|sap|dinh|can|tinh|tam|duoc|dang|roi|xong|nhac|ghi|luc|hom|ngay|thang|tuan|nhan|chuyen|ck|phai|goc|lai suat)\\b");
    public static final Pattern UNCERTAIN = Pattern.compile("\\b(?:hua|hen|khat|xin no|dinh vay|dinh cho|dinh tra|tinh vay|tinh cho|tinh tra|can vay|can muon|co nen|co the|hinh nhu|tam tinh|xin gia han|doi luong|khi nao|neu|se|sap|chac|chua|khong|ko|du tinh|du dinh|du kien|muon vay|muon tra|hoi vay|hoi muon|xin vay|xin muon|cho muon ho|vay ho|vay gium|tra ho|tra gium|tra dum|dung ten|ngay mai|tuan sau|thang sau|mai moi|duoc khong|duoc ko|duoc chua)\\b");
    public static final Pattern DEBT_WORDS = Pattern.compile("\\b(?:no|vay|muon|thieu|tra|thu hoi|thu duoc|nhan lai|tat toan)\\b");
    public static final Pattern DONE_WORDS = Pattern.compile("\\b(?:da|vua|moi|roi|rui|xong)\\b");
    public static final Pattern PARTIAL = Pattern.compile("^"+NAME+" "+DONE+"tra(?: bot| them| truoc)? "+AMT+"(?: roi)?$");
    public static final Pattern MISSING_AMOUNT = Pattern.compile("^"+NAME+" "+DONE+RETURN+" (?:cho )?"+SELF+"$");

    // validName
    public static final Pattern TUAN_TAM_THANG_TIEN = Pattern.compile("(?iuU)\\b(?:Tuấn|Tâm|Thắng|Tiến|Đăng|Nhân|Hồ|Định|Tú|Tư|Thêm|Trà)\\b");
    public static final Pattern TOI_TUI_TO_EM = Pattern.compile("toi|tui|t|to|em|di|con|da|vua|moi|(?:toi|minh|tui|t|em) (?:da|vua|moi)");
    public static final Pattern MINH_TO_NO_NGUOI = Pattern.compile("(?iuU)mình|tớ|nó|người ta|bạn ấy|anh ấy|chị ấy");

    // isLoan
    public static final Pattern VAY_MUON_NO_THIEU = Pattern.compile("(?iuU).*\\b(?:vay|mượn|nợ|no|muon|thiếu|thieu)\\b.*");

    // queryAlias
    public static final Pattern XEM_TONG_SO_DANH = 
            Pattern.compile("(?:xem |tong |so |danh sach )?(?:no phai tra|khoan phai tra|phai tra|tien di vay|tien da vay|cac khoan vay|tien vay)(?: la)?(?: "+HOW+")?");
    public static final Pattern DANG_CON_VAY_MUON = 
            Pattern.compile(ME+"(?:dang |con )?(?:vay|muon|thieu)(?: tien)? (?:cua )?(?:nhung )?ai(?: "+HOW+")?");
    public static final Pattern XEM_TONG_SO_DANH_2 = 
            Pattern.compile("(?:xem |tong |so |danh sach )?(?:no phai thu|khoan phai thu|phai thu|tien cho vay|tien cho muon|cac khoan cho vay)(?: la)?(?: "+HOW+")?");
    public static final Pattern NHUNG_AI_DANG_CON = 
            Pattern.compile("(?:nhung )?ai (?:dang |con )?(?:vay|muon|thieu)(?: tien)? (?:cua )?"+SELF+"(?: "+HOW+")?");
    public static final Pattern DANG_DA_CHO_NHUNG = Pattern.compile(ME+"(?:dang |da )?cho (?:nhung )?ai (?:vay|muon)(?: tien)?");
    public static final Pattern XEM_BAO_CAO_TONG = 
            Pattern.compile("(?:xem |bao cao |tong ket |tong hop |thong ke )?(?:cong no|so no hai chieu|no hai chieu|no va phai thu|phai thu va phai tra)");

    // parse
    public static final Pattern MINH = Pattern.compile("\\bMinh\\b");
    public static final Pattern MUON_VAY_TRA_LAI = Pattern.compile("(?iuU).*\\b(?:muốn|váy|trà|lãi|vậy mà)\\b.*");
    public static final Pattern ROI_DO_XONG_RUI = Pattern.compile(" (?:roi do|xong roi|roi|rui|xong|nhe|nha)$");

    private DebtLanguagePatterns() {
    }
}
