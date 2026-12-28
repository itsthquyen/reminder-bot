package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseReportService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseReportPatterns {

    // webAsk
    public static final Pattern ENDING_PUNCTUATION = Pattern.compile("[.!?]+$");
    public static final Pattern THE_CON_HOM_NAY = 
            Pattern.compile("(?:the |con )?(?:hom nay|hom qua|hom kia|thang nay|thang truoc|tuan nay|tuan truoc|thang \\d{1,2}(?:/\\d{4})?)(?: thi sao)?");

    // ask
    public static final Pattern DANH_SACH_VI_SO = Pattern.compile("danh sach vi|so du vi|tong tien cac vi|cac vi");
    public static final Pattern LICH_SU_UNG_HO = Pattern.compile("lich su (?:ung ho|chuyen vi)");
    public static final Pattern CONG_NO_HAI_CHIEU = Pattern.compile("cong no|no hai chieu|tong hop cong no");
    public static final Pattern NGAN_SACH_HAN_MUC = Pattern.compile("(?:ngan sach|han muc)(?: .*)?|quy tac chi tieu");
    public static final Pattern TOI_MINH_DANG_CON = 
            Pattern.compile("(?:toi |minh )?(?:dang |con )?no (?:ai|.* bao nhieu(?: tien)?)|so no|tong no|ai no toi|ai con no toi|so phai thu|tong phai thu|.+ no toi bao nhieu|lich su phai thu .*|lich su no .*");
    public static final Pattern THU_CHI_TONG_TIEN = 
            Pattern.compile(".*\\b(thu chi|tong thu|tong chi|tong tien ra|chi tieu|thu nhap|tien an|an uong|di lai|mua sam|luu tru|sinh hoat|con bao nhieu tien)\\b.*");
    public static final Pattern TRA_NO_SO_KHOAN = 
            Pattern.compile(".*\\b(tra no|so no|khoan chi|khoan thu|ngan sach|han muc|phai thu|da tra|toi no)\\b.*");

    // savedBill
    public static final Pattern TIEN_DIEN_NUOC_MANG = 
            Pattern.compile("^(tien (?:dien|nuoc|mang|nha|tro) thang \\d{1,2}(?:/\\d{4})?) (?:la )?(?:bao nhieu|bn)(?: tien)?$");

    // summary
    public static final Pattern TUAN_NAM_NAY_TRUOC = Pattern.compile(".*\\b(?:tuan|nam nay|nam truoc|ngay \\d+|thang \\d+|mai|ngay kia)\\b.*");

    private ExpenseReportPatterns() {
    }

    public static Pattern word(String text) {
        return Pattern.compile("\\b"+Pattern.quote(text)+"\\b");
    }
}
