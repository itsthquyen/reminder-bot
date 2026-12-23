package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseCommandParser dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseCommandParserPatterns {

    public static final Pattern FIX = Pattern.compile(
            "^(?:/sua(?:@\\w+)?|/edit(?:@\\w+)?|sua(?: lai)?|chinh(?: sua)?(?: lai)?|doi(?: lai)?|cap nhat(?: lai)?)"
            + "( khoan(?: chi| thu)?)? (#)?(\\d{1,18}) (?:(?:thanh|sang|la) )?(.+)$");
    public static final Pattern TITLE = Pattern.compile(
            "^(?:sua(?: lai)?|chinh sua|doi(?: ten)?|cap nhat) (?:tieu de )?"
            + "(?:(khoan(?: chi| thu)?|giao dich|ghi chu|anh) )?#(\\d{1,18})(?: *: *| +)(.+)$");
    public static final Pattern MEAL = Pattern.compile("\\b(?:an|bua|com) (sang|trua|toi)\\b");
    public static final Pattern FOOD_QUERY = Pattern.compile("\\b(?:an uong|tien an|do an|tien com|an|uong|bua an|com)\\b");
    public static final Pattern COST_QUERY = Pattern.compile("\\b(?:bao nhieu|bao nhiu|bn|bnh|may tien|het may|tong chi|tong tien|chi tiet|thong ke|het nhiu)\\b");
    public static final Pattern MONTH_PAIR = Pattern.compile("\\bthang (\\d{1,2})(?:\\s*[-–,]\\s*| (?:va |den |toi )?)(?:thang )?(\\d{1,2})(?:/(\\d{4}))?\\b(?!/)");
    public static final Pattern NET =Pattern.compile("\\b(?:thu chi|chi thu|so du|con lai|con bao nhieu tien|du bao nhieu|tiet kiem duoc|chenh lech|dong tien)\\b");
    public static final Pattern RECEIPTS = Pattern.compile("\\b(?:thu nhap|tong thu|khoan thu|tien vao|thu ve|thu duoc|kiem duoc|nhan (?:duoc )?(?:bao nhieu|bn|may tien)|thu bao nhieu|luong (?:bao nhieu|bn))\\b");

    // titleEdit
    public static final Pattern TITLE_EDIT_PATTERN = Pattern.compile("[ \\t]+");
    public static final Pattern SUA_DOI = Pattern.compile("(?iuU)^(?:sữa|đợi|đói) .*");
    public static final Pattern THANH_SANG_LA = Pattern.compile("(?iuU)^(?:thành|thanh|sang|là|la) +");
    public static final Pattern THANH_SANG_LA_2 = Pattern.compile("thanh|sang|la");

    // fixCommand
    public static final Pattern FIX_COMMAND_PATTERN = Pattern.compile("[.!?]+$");

    // period
    public static final Pattern HOM_NAY_QUA_KIA = 
            Pattern.compile("\\b(?:hom (?:nay|qua|kia)|(?:tuan|thang) (?:nay|truoc)|thang \\d{1,2}(?:/\\d{4})?)\\b");

    // foodFilter
    public static final Pattern CALO_KCAL_GAM_KILOGRAM = 
            Pattern.compile(".*\\b(?:calo|kcal|gam|kilogram|kg|may bua|bao nhieu bua|bao nhieu lan)\\b.*");

    // reportLanguage
    public static final Pattern BNH_BNHIU_BAO_NHIU = Pattern.compile("\\b(?:bnh|bnhiu|bao nhiu|duoc nhieu|dc nhieu|may dong)\\b");
    public static final Pattern QUA_BUA_CHAY_KIEM = Pattern.compile("^(?:qua|bua qua) (?=chay |kiem |thu |luong )");
    public static final Pattern NAY_BUA_CHAY_KIEM = Pattern.compile("^(?:nay|bua nay) (?=chay |kiem |thu |luong )");
    public static final Pattern TU_DAU_THANG_NAY = Pattern.compile("\\b(?:tu )?dau thang(?: nay)?(?: (?:den|toi) (?:gio|nay))?\\b");
    public static final Pattern THANG_ROI_VUA = Pattern.compile("\\b(?:thang roi|thang vua roi)\\b");
    public static final Pattern THG_0_1 = Pattern.compile("\\b(?:thg ?|t)(0?[1-9]|1[0-2])\\b");

    private ExpenseCommandParserPatterns() {
    }
}
