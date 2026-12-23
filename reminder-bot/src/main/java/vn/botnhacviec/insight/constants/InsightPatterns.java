package vn.botnhacviec.insight.constants;

import java.util.regex.Pattern;

/** Mẫu câu hỏi về hạn mức, tổng kết tuần và chi bất thường. Viết trên câu đã bỏ dấu. */
public final class InsightPatterns {

    private static final String SPEND = "(?:tieu|xai|chi)";
    private static final String HOW_MUCH = "(?:bao nhieu|bao nhiu|nhieu|nhiu|bn)(?: tien)?";
    private static final String WHEN = "(?:hom nay|nay|mai|ngay mai|cuoi tuan nay|cuoi tuan|tu gio (?:den|toi) cuoi thang|tu gio|thang nay|gio|bay gio|the con|con|vay|minh|toi)";

    // ---- tiêu được bao nhiêu
    public static final Pattern DAILY = Pattern.compile("^(?:" + WHEN + "[, ]+)*(?:(?:nen )?" + SPEND + "(?: them)? duoc(?: them)?(?: toi da)? " + HOW_MUCH + "(?: tien)?(?: nua)?"
            + "|duoc " + SPEND + "(?: them)? " + HOW_MUCH + "(?: nua)?"
            + "|" + SPEND + " " + HOW_MUCH + " la (?:vua|du|hop ly)"
            + "|moi ngay(?: con| minh| toi)*(?: nen| duoc)*(?: " + SPEND + ")?(?: duoc)? " + HOW_MUCH + "(?: la vua)?)$");
    public static final Pattern TOMORROW = Pattern.compile("^(?:the |con |the con |vay )*(?:mai|ngay mai)(?: thi sao)?$|^(?:ngay )?mai .*\\b" + SPEND + "\\b.*");
    public static final Pattern TODAY_WORD = Pattern.compile(".*\\b(?:hom nay|nay|nua|them|bay gio|gio)\\b.*");
    public static final Pattern WEEKEND = Pattern.compile(".*\\bcuoi tuan\\b.*");
    public static final Pattern STILL_LEFT = Pattern.compile("^(?:gio |bay gio |vay )*con (?:lai )?" + HOW_MUCH + "$");
    public static final Pattern DAILY_CATEGORY = Pattern.compile("^(?:rieng |the |con |chi tinh )+(.+?)(?: thi sao| thoi| bao nhieu)$");
    public static final Pattern FROM_DAY = Pattern.compile("^tinh lai tu (.+)$");
    public static final Pattern CAN_BUY = Pattern.compile("^(?:mua|lay|sam)(?: cai| con| mot| chiec)?(?: .*)? (?:duoc|noi) (?:khong|chua)$");
    public static final Pattern WHAT_IF = Pattern.compile("^neu (?:tieu|chi|mua|xai)\\b.*|^tru (?:tien )?.*\\b(?:thi sao|con bao nhieu)$");
    public static final Pattern WHY_SO_LOW = Pattern.compile("^sao (?:it|thap|nhieu)(?: vay| the| qua)*$");
    public static final Pattern WITH_BILLS = Pattern.compile("^co tinh (?:ca )?hoa don.*");
    public static final Pattern CARRY_OVER = Pattern.compile(".*\\b(?:tinh bu|bu (?:qua|sang)|chuyen sang thang sau)\\b.*");
    public static final Pattern LAST_MONTH = Pattern.compile("^(?:lay |dat )?(?:theo|giong|nhu) thang truoc$");
    public static final Pattern SUGGEST = Pattern.compile(".*\\bbao nhieu la (?:hop ly|vua|du)\\b.*|^goi y(?: giup)?$");
    public static final Pattern WEEKLY_PERIOD = Pattern.compile("^chia theo tuan(?: di)?$|^(?:minh |toi )?luong tuan$");
    public static final Pattern PAY_DAY = Pattern.compile("^(?:minh |toi )?luong ve ngay (\\d{1,2})$");
    public static final Pattern NOT_NOW = Pattern.compile("^(?:khong (?:muon |can )?dat|de luc khac|de sau|thoi)$");
    public static final Pattern ONLY_CATEGORY = Pattern.compile("^chi tinh (.+?)(?: thoi)?$");
    public static final Pattern MONTHLY_AMOUNT = Pattern.compile("(?iuU)(?: (?:một|mot|1|mỗi|moi|hàng|hang) (?:tháng|thang)| ?/ ?(?:tháng|thang))$|^(?:à|a) ");
    public static final Pattern MONTH_TOTAL = Pattern.compile("^(?:dat )?(?:ngan sach|han muc)(?: ca)? thang(?: nay)?(?: la)? \\d.*$|^(?:minh |toi )?chi co \\d.* cho (?:ca )?thang nay$|^thang nay (?:minh |toi )?(?:chi )?" + SPEND + " toi da \\d.*$");
    public static final Pattern EXCLUDE_ENTRY = Pattern.compile("^bo (?:khoan|cai) (?:do|nay|vua roi) (?:ra )?(?:khoi|ngoai) han muc$|^(?:khoan|cai) (?:do|nay) (?:la )?(?:mot|1) lan thoi$|^(?:khoan|cai) (?:do|nay) la tien chung$|^(?:dung|khong) tinh (?:khoan|cai) (?:do|nay)(?: vao han muc)?$");
    public static final Pattern OVER_LAST_MONTH = Pattern.compile("^thang truoc (?:minh |toi )?(?:co )?(?:vuot|lo)(?: han muc| ngan sach)?(?: khong)?$");

    // ---- mức cảnh báo
    public static final Pattern ALERT_PERCENT = Pattern.compile("^(?:den |toi |tu )?(\\d{2,3}) ?(?:%|phan tram)(?: tro len)? (?:thi |la )?(?:bao|canh bao|nhac)(?: (?:minh|toi))?$");
    public static final Pattern ALERT_NEAR = Pattern.compile("^(?:gan het|sap het)(?: han muc)? (?:hay|thi|moi) bao(?: minh| toi)?$");
    public static final Pattern ALERT_OVER = Pattern.compile("^vuot(?: han muc)?(?: thi)? moi bao(?: thoi)?$");
    public static final Pattern ALERT_OFF = Pattern.compile("^(?:thang nay ke,? )?(?:dung|thoi|khoi|tat) (?:bao|canh bao)(?: han muc| cai nay| nhom nay| nua)*$");
    public static final Pattern ALERT_ONCE = Pattern.compile("^bao (?:mot|1) lan thoi\\b.*");
    public static final Pattern ALERT_STATUS = Pattern.compile("^sao (?:chua|khong) thay bao gi$");
    public static final Pattern RAISE = Pattern.compile("^(nang|tang|noi|ha|giam)(?: han muc)? (len|xuong|them|bot) (\\d.*)$");
    public static final Pattern SAME_FOR = Pattern.compile("^(\\p{L}[\\p{L} ]+?) cung (\\d.*)$");
    public static final Pattern NEXT_MONTH_SAME = Pattern.compile("^thang sau (?:van|cung) (?:vay|the|nhu vay)$");
    public static final Pattern DAILY_UNTIL_END = Pattern.compile("^tu gio (?:den|toi) cuoi thang moi ngay(?: con| minh)?(?: duoc)?(?: " + SPEND + ")?(?: duoc)? " + HOW_MUCH + "$");
    public static final Pattern LIMIT_THIS = Pattern.compile("^(?:dat )?han muc (\\d.*) cho (?:nhom|cai) nay$");

    // ---- tổng kết tuần
    public static final Pattern WEEKLY_ON = Pattern.compile("^bat tong ket tuan$|^(?:moi|cuoi|hang|toi|sang|chu nhat|thu (?:hai|ba|tu|nam|sau|bay|[2-7])) .*(?:gui|tong ket|bao cao)\\b.*\\b(?:tien|chi tieu|thu chi)\\b.*|^tong ket (?:chi tieu|thu chi|tien) (?:moi|hang|cuoi) tuan$");
    public static final Pattern WEEKLY_OFF = Pattern.compile("^(?:tat|bo|ngung|dung) (?:gui )?tong ket tuan$");
    public static final Pattern WEEKLY_SHOW = Pattern.compile("^(?:cho )?xem (?:thu )?(?:tong ket tuan|bay gio|ngay|luon)$|^(?:xem )?tong ket tuan(?: nay)?$");
    public static final Pattern WEEKLY_LAST = Pattern.compile("^(?:con |the )*tuan truoc(?: nua)?(?: thi sao)?$");
    public static final Pattern WEEKLY_TIME = Pattern.compile("^(?:a )?(?:(?:doi|chuyen|gui)(?: qua| sang)? |luc )(?=.*(?:\\d|sang|trua|chieu|toi|thu|chu nhat)).+$");
    public static final Pattern WEEKLY_DAY = Pattern.compile("\\b(?:thu (?:[2-7]|hai|ba|tu|nam|sau|bay)|chu nhat|cn)\\b");
    public static final Pattern CLOCK = Pattern.compile("\\d{1,2} ?(?:h|gio|:)");
    public static final Pattern WEEKLY_SKIP = Pattern.compile("^tuan nay (?:dung|khoi|khong)(?: can)? gui$");
    public static final Pattern OFF = Pattern.compile("^(?:thoi )?(?:tat|bo|huy)(?: di| het)?$");
    public static final Pattern STYLE_SHORT = Pattern.compile("^(?:cho )?ngan gon(?: thoi| lai)?$");
    public static final Pattern STYLE_FULL = Pattern.compile("^(?:cho )?(?:day du|chi tiet)(?: nhu cu| lai)?$");
    public static final Pattern WITH_COMPARE = Pattern.compile("^so voi tuan truoc(?: nua)?$");
    public static final Pattern WITH_CHART = Pattern.compile("^(?:kem|them) bieu do.*");
    public static final Pattern WITH_DEBTS = Pattern.compile("^them (?:phan )?(?:ai dang no|no|cong no).*");
    public static final Pattern WITH_BILLS_TOO = Pattern.compile("^them hoa don.*");

    // ---- chi bất thường
    public static final Pattern UNUSUAL_ON = Pattern.compile("^bat bao chi bat thuong$|^bao (?:minh |toi )?khi (?:minh )?chi (?:nhieu |tieu )?bat thuong$|^chi nhieu qua thi (?:canh bao|bao|nhac).*|^thay thang nao .*qua tay.*");
    public static final Pattern UNUSUAL_OFF = Pattern.compile("^(?:tat|bo|dung) bao chi bat thuong$");
    public static final Pattern UNUSUAL_TIMES = Pattern.compile("^(?:thoi )?(?:(gap ruoi)|(gap doi)|(gap ba)|hon (\\d{1,3}) ?%)(?: moi bao| di| thoi)*$");
    public static final Pattern UNUSUAL_MIN = Pattern.compile("^(?:chenh|hon|lech) (?:tren |tu |hon )?(\\d.*?) (?:moi|thi) bao$");
    public static final Pattern UNUSUAL_MONTHS = Pattern.compile("^so voi (\\d{1,2}) thang (?:gan nhat|gan day|truoc)$");
    public static final Pattern UNUSUAL_EXCLUDE = Pattern.compile("^(?:tru|bo|dung tinh) (.+?)(?: ra)?$");
    public static final Pattern UNUSUAL_ONLY = Pattern.compile("^chi theo doi (.+?)(?: thoi)?$");
    public static final Pattern UNUSUAL_ADD = Pattern.compile("^them (?:ca )?(.+)$");
    public static final Pattern UNUSUAL_NOW = Pattern.compile("^bao ngay(?: chu.*| di| luon)?$");
    public static final Pattern UNUSUAL_WEEKLY = Pattern.compile("^gop vao tong ket tuan$");
    public static final Pattern UNUSUAL_ONCE = Pattern.compile("^moi thang bao (?:mot|1) lan thoi$");
    public static final Pattern UNUSUAL_STATUS = Pattern.compile("^(?:co |dang )*bat (?:khong|chua)$");
    public static final Pattern UNUSUAL_NEW_USER = Pattern.compile("^moi (?:dung|xai) bot.*");
    public static final Pattern ANY_UNUSUAL = Pattern.compile("^(?:thang nay )?co (?:gi|khoan nao|nhom nao) bat thuong khong$");
    public static final Pattern WHICH_ONES = Pattern.compile("^(?:khoan nao|sao lai|vi sao|tai sao)(?: vay| the| do)?$");
    public static final Pattern IT_IS_FINE = Pattern.compile("^(?:cai do |nhom do )?binh thuong ma.*");
    public static final Pattern HAS_REASON = Pattern.compile("^(?:a )?(?:thang nay )?(?:co|tai|vi) (?:dam (?:cuoi|gio|tiec|hoi)|sinh nhat|gio|tiec)\\b.*");
    public static final Pattern STOP_CATEGORY = Pattern.compile("^dung bao (?:nhom|cai) nay(?: nua)?$");
    public static final Pattern ACKNOWLEDGED = Pattern.compile("^(?:(?:u|uh|ok|um) )?(?:minh )?biet(?: roi)?$");
    public static final Pattern PHRASE_SEPARATOR = Pattern.compile("(?iuU)\\s*,\\s*|\\s+(?:và|va|với|voi)\\s+");
    public static final Pattern MONEY_WORD = Pattern.compile("(?iu)^(?:tiền|tien) ");

    // ---- so sánh
    public static final Pattern COMPARE = Pattern.compile("^so (?:chi )?(?:thang nay )?(?:voi|sanh voi) thang truoc(?: the nao| thi sao)?$|^(?:tang hay giam|vay la nhieu hay it)$|^(?:dao nay |thang nay )?(?:minh )?(?:tieu|xai|chi)(?: tieu)? co nhieu khong$");
    public static final Pattern COMPARE_CATEGORY = Pattern.compile("^(?:thang nay |dao nay )(.+?) (?:co )?(?:ton|nhieu) khong$");
    public static final Pattern COMPARE_TOP = Pattern.compile("^nhom nao (tang|giam)(?: nhieu nhat| manh nhat)?$");
    public static final Pattern COMPARE_LAST_YEAR = Pattern.compile("^so voi (?:cung ky )?nam ngoai$");
    public static final Pattern COMPARE_WEEK = Pattern.compile("^(?:tinh |so )?theo tuan(?: di)?$");
    public static final Pattern COMPARE_WITHOUT = Pattern.compile("^bo (?:khoan )?(.+?) ra(?: roi)? so lai$");
    public static final Pattern OTHER_CATEGORY = Pattern.compile("^(?:the )?con (.+?)(?: thi sao)?$");
    public static final Pattern CHART = Pattern.compile("^ve bieu do(?: xem)?$");

    // ---- xem khoản của một nhóm
    public static final Pattern SHOW_ENTRIES = Pattern.compile("^(?:cho )?xem tung khoan$|^co " + HOW_MUCH + " khoan$|^" + SPEND + " (?:gi|cai gi) (?:ma )?(?:lam|nhieu)(?: the| vay)?$");
    public static final Pattern THIS_WEEK_BETTER = Pattern.compile("^tuan nay (?:da )?(?:do|giam|it hon)(?: hon)? chua$");
    public static final Pattern LARGEST = Pattern.compile("^khoan nao (?:lon|nhieu|to) nhat$");
    public static final Pattern LARGEST_MONTH = Pattern.compile("^thang nao (?:ton|nhieu|tieu nhieu|chi nhieu) nhat(?: (?:nam nay|trong nam))?$");
    public static final Pattern MONTHLY_AVERAGE = Pattern.compile("^(?:trung binh|binh quan) (?:mot|moi|1) thang(?: (?:minh )?" + SPEND + ")? " + HOW_MUCH + "$");
    public static final Pattern WRONG_CATEGORY = Pattern.compile("^(?:khoan|cai) (?:do|nay|vua roi)(,? (?:tinh |ghi )?sai nhom,?)?(?: phai)? la (.+?)(?: chu| moi dung)?$");
    public static final Pattern REMIND_SAVING = Pattern.compile("^thang sau nhac (?:minh |toi )?tiet kiem (?:nhom|cai|khoan) nay$");
    public static final Pattern LIST_LIMITS = Pattern.compile("^(?:dang |minh |da )*(?:dat|co) (?:nhung )?han muc (?:nao|gi)(?: roi)?$|^(?:dang |minh |da )*(?:dat|co) nhung han muc nao$");
    /** “tháng này cà phê chỉ tiêu tối đa 500k”, “giới hạn con cái 2tr”. */
    public static final Pattern CATEGORY_LIMIT = Pattern.compile("^(?:thang nay )?(.+?) (?:chi )?" + SPEND + " toi da \\d.*$|^(?:dat |cho )?(?:gioi han|han muc|ngan sach)(?: chi tieu| chi| tieu)?(?: cho)? (.+?)(?: la| toi da| khoang)? \\d.*$");

    /** Câu hỏi tiếp mà báo cáo thu chi có sẵn chưa trả lời được. */
    public static final Pattern BEYOND_REPORT = Pattern.compile(".*\\b(?:nam ngoai|theo tuan|so lai|trung binh|binh quan|thang nao|vay la nhieu)\\b.*");

    private InsightPatterns() {
    }
}
