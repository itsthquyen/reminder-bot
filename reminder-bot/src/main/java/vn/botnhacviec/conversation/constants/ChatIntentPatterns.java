package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ChatIntent dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ChatIntentPatterns {

    // “Nhạc” khác “nhắc”. Chỉ nhận từ có dấu đúng hoặc cách gõ không dấu.
    public static final Pattern REQUEST = Pattern.compile(
            "(?iuU)(?:^|\\s)(?:nhắc|nhac|đặt lịch|dat lich|hẹn giờ|hen gio|remind|tạo nhắc|tao nhac)(?=\\s|[:,.!?]|$)");
    public static final String FIELD = "(?:pass|wifi|sdt|stk|taikhoan|diachi|sinhnhat|ngay sinh|bienso|email|cccd"
            + "|cmnd|ma (?:pin|cua|phong|dat cho|don hang|so thue|khach hang|sinh vien)|mssv|mst|so phong|phong hoc"
            + "|ten dang nhap|username|so the|so ho chieu|link|mat ma|gia tien|tien (?:dien|nuoc|tro|nha)"
            + "|ma (?:wifi|bao mat|so|the|ve|khoa|giam gia|van don|don|hop dong|pin|tu do)|pin|so (?:nha|hop dong|bao hiem))";
    public static final Pattern FIELD_START = Pattern.compile("^(?:(?:cai|so|thong tin) )?" + FIELD + "\\b");
    public static final Pattern ASSIGN = Pattern.compile("(?:\\bla\\s+|[:=]\\s*)\\S");
    public static final Pattern PLACE = Pattern.compile("^(?:(?:minh|toi|tui|t|em) )?"
            + "(?:(?:xe|xe may|oto|o to|chia khoa|vi|bop|giay to|ho chieu|the xe|kinh|sdt|laptop|tai nghe)\\b.{0,55}?"
            + "\\b(?:de|cat|gui|dau|do|nam|o)|(?:de|cat|gui|dau|do) (?:xe|chia khoa|vi|bop|giay to|ho chieu|the xe|sdt|laptop))"
            + " (?:o |tai |trong |tren |duoi )?\\S");
    public static final Pattern QUESTION = Pattern.compile(
            "\\b(?:may gio|may h|may g|khi nao|bao gio|o dau|de dau|gui dau|cho nao|bao nhieu|la (?:gi|j|ai|may)"
            + "|the nao|gui lai|xem lai|tim lai|cho (?:minh|toi|tui|em|anh|chi|t) xem|co (?:lich|viec|gi) (?:gi|nao|khong|ko|k)"
            + "|ngay nao|hom nao|thu may|luc nao|con nho|nho khong)\\b"
            + "|^(?:tim(?! viec)|tra cuu|xem (?:lich|lai|anh|ghi chu)|hoi(?! [\\d])|lay lai|kiem giup|doc lai|nhac lai cho)\\b"
            + "| (?:dau|gi|j|nao|may|ko|khong|k|hong|hok|chua nhi|nhi)[.!]*$");

    // states
    public static final Pattern LA = Pattern.compile("(?sU).*(?:\\blà\\b|=).*");
    public static final Pattern NAO_GI_BAO_LAU = 
            Pattern.compile("(?sU).*(?:\\b(?:nào|gì|bao lâu|bao nhiêu|bao giờ|mấy|đâu)\\b|\\blà ai\\b|\\bai là\\b).*");
    public static final Pattern AI_DAU_CAI_GI = 
            Pattern.compile("^(?:ai|dau|cai gi|day|do|kia|(?:cai|khoan|viec|chuyen|dieu|nguoi|con|mon) (?:do|nay|kia|ay|vua roi)|bay gio|gio|hom nay|hinh nhu|co phai|co ve|chac|co le|cho (?:toi|minh)|thong bao|hay|lam on|toi (?:can|muon)|minh (?:can|muon)|nhung|mo|tra loi|phat|bat|tat|gui|viet|goi|doc|nghe|choi)\\b.*|.*\\b(?:nen la|co phai la|duoc coi la|neu|dung la|phan lon la)\\b.*|.* la .+ hay .+|.* la (?:ngay )?(?:hom qua|hom kia|bua qua|hom nay)(?: co| ma)?[.!]*");

    // detect
    public static final Pattern DUNG_KHOI_KHONG_KO = Pattern.compile("^(?:dung|khoi|khong|ko|k) (?:nhac|luu|ghi|tao lich|dat lich)\\b.*");
    public static final Pattern XEM_LIET_KE_DS = Pattern.compile("(?:xem |liet ke |ds |danh sach )?(?:tat ca )?ghi chu(?: cua (?:toi|minh))?[?!.]*");
    public static final Pattern XEM_DS_DANH_SACH = 
            Pattern.compile("(?:xem |ds |danh sach )?(?:lich|lich nhac|viec sap toi|nhac viec)(?: cua (?:toi|minh))?[?!.]*");
    public static final Pattern MAI_HOM_NAY_NGAY = 
            Pattern.compile(".*\\b(?:mai|hom nay|ngay kia|moi ngay|hang ngay|\\d+ *(?:phut|tieng|gio|[hg]\\d*|p)|\\d+:\\d+)\\b.*");
    public static final Pattern DUNG_KHOI_KHONG_KO_2 = 
            Pattern.compile(".*\\b(?:dung|khoi|khong|ko|k)(?: can| muon)? (?:nhac|dat lich|hen gio|tao nhac)\\b.*");
    public static final Pattern LOI_NHAC_LICH_DUOC = Pattern.compile(".*\\b(?:loi nhac|lich nhac|duoc nhac|da nhac|co nhac|may gio nhac)\\b.*");
    public static final Pattern NHAC_TOI_MINH_LUC = Pattern.compile(".*\\b(?:nhac|nhac toi|nhac minh) (?:luc )?(?:may gio|khi nao|bao gio).*");
    public static final Pattern NHO_MAI_HOM_NAY = Pattern.compile("^nho (?:mai|hom nay|ngay mai|\\d+[hg]\\d*)\\b.*");
    public static final Pattern LICH_XEM_MAI_NGAY = 
            Pattern.compile("^(?:lich |xem lich )?(?:mai|ngay mai|ngmai|hom nay|hnay|ngay kia)(?: (?:co )?(?:lich|viec|gi|j|lam gi|lam j))?[?!.]*");
    public static final Pattern PASS_WIFI_LA = Pattern.compile("^(?:pass|wifi)\\b.*(?: la |[:=] *)\\S+\\?$");
    public static final Pattern DE_CHO_NAO_CAT = 
            Pattern.compile(".*\\b(?:de cho nao|cat dau|cat o dau|nam dau|dau roi|de o cho nao|da luu chua|tang may|o tang may|so may|ten gi|la bao nhieu)\\b.*");
    public static final Pattern MINH_TOI_TUI_EM = 
            Pattern.compile("^(?:(?:minh|toi|tui|t|em) )?(?:(?:vua|moi|da) )?(?:de|cat|bo|dat|gui|dau|do) (?:chum |cai |chiec |bo )?(?:chia khoa|chia khoa xe|ho chieu|vi|xe|the xe|kinh|sdt|tai nghe|ho so|giay to|lap top|laptop|sac du phong|giay dang ky|bang lai|so ho khau)\\b.* (?:o|tai|trong|tren|duoi|ngan|tu|tang|ham|cot|ke|ban) .+");
    public static final Pattern SE_SAP_MAI_NGAY = Pattern.compile(".*\\b(?:se|sap|mai|ngay kia|khong|chua|dung|dinh|nen|muon|luc)\\b.*");
    public static final Pattern NHAC_LUC = Pattern.compile(".*\\b(?:nhac|luc|\\d+[hg]\\d*)\\b.*");
    public static final Pattern HTTPS = Pattern.compile(".* (?:\\S*\\d\\S*|\\S+@\\S+|https?://\\S+)(?: .*)?");
    public static final Pattern DIACHI_SINHNHAT_NGAY_SINH = Pattern.compile("^(?:diachi|sinhnhat|ngay sinh) .+ (?:o|tai|ngay) .+");
    public static final Pattern MINH_TOI_TUI_EM_2 = Pattern.compile("^(?:minh|toi|tui|em|t) (?:ten la|sinh ngay)\\b.*");
    public static final Pattern MINH_TOI_TUI_EM_3 = Pattern.compile("^(?:minh|toi|tui|em|t) (?:ten la|sinh ngay|song o|o tai|lam viec tai|thich) .+");
    public static final Pattern TEN_NHA_CONG_TY = Pattern.compile("^(?:ten|nha|cong ty|truong|lop|que) (?:minh|toi|tui|em) (?:la|o|tai) .+");
    public static final Pattern DETECT_PATTERN_1_40_CO_SDT = 
            Pattern.compile("^(?:[\\p{L} ]{1,40}) (?:co (?:sdt|stk|email)(?! (?:nao|gi|moi))|sinh ngay|la (?:sdt|stk|email|pass)) .+");
    public static final Pattern MAI_HOM_NAY_NGAY_2 = Pattern.compile(".*\\b(?:mai|hom nay|ngay kia|luc|\\d+[hg]\\d*)\\b.*");
    public static final Pattern DETECT_PATTERN_1_32_CUA_MINH = Pattern.compile("^(?:[\\p{L} ]{1,32}) (?:cua (?:minh|toi|tui|em|t)|yeu thich) la .+");
    public static final Pattern MINH_TOI_TUI_EM_4 = 
            Pattern.compile("^(?:minh|toi|tui|em|t) (?:da )?(?:de|cat|gui|dau) .+ (?:o|tai|trong|tren|duoi) .+");
    public static final Pattern DETECT_PATTERN_1_48_LA = Pattern.compile("^[\\p{L}\\d][\\p{L}\\d ._-]{1,48} (?:la|=) .+");
    public static final Pattern MAI_HOM_NAY_NGAY_3 = Pattern.compile(".*\\b(?:mai|hom nay|ngay kia|luc|\\d+[hg]\\d*|nhac|khong)\\b.*");

    private ChatIntentPatterns() {
    }
}
