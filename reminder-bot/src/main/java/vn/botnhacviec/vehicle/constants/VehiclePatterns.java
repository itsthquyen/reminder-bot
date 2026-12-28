package vn.botnhacviec.vehicle.constants;

import java.util.regex.Pattern;

/** Mẫu câu về xe cộ, viết trên câu đã bỏ dấu. */
public final class VehiclePatterns {

    private static final String SERVICE_WORDS = "(?:thay (?:nhot|dau(?: may)?|lop|loc gio|loc dau|ma phanh|bugi|nuoc lam mat|binh ac quy|ac quy|binh|xich|nhong(?: sen dia)?|day curoa)|bao duong|rua kim phun|ve sinh (?:kim phun|noi)|can chinh)";
    private static final String PAPER_WORDS = "(?:dang kiem|bao hiem(?: xe)?|phi duong bo|bang lai|giay phep lai xe|dang ky xe)";
    private static final String AFTER_NAME = "(?:vua|moi|da|dang|chay|o|luc|het|hom|di|toi|thi|duoc|bi|han|cua|roi|ay|nay|do|bien|voi|va|bao|la|khi|ra|len|thay|co|nao)";
    private static final String KM = "(\\d{1,3}(?:[.,]\\d{3})+|\\d{1,3} ?(?:k|nghin|ngan)|\\d{3,6})";

    public static final Pattern SERVICE = Pattern.compile("\\b(" + SERVICE_WORDS + ")\\b");
    public static final Pattern PAPER = Pattern.compile("\\b(" + PAPER_WORDS + ")\\b");
    /** xe máy, con Wave, chiếc Vios, xe của vợ. */
    public static final Pattern NAME = Pattern.compile("\\b(xe cua (?:vo|chong|me|bo|ba|con|em|anh|chi)|o to|(?:con|chiec|xe)(?: (?!" + AFTER_NAME + "\\b)[\\p{L}][\\p{L}\\d]*){1,2})\\b");
    public static final Pattern KM_AMOUNT = Pattern.compile("(?<![\\d/.,])" + KM + "(?: ?(?:km|cay|ki lo met))?(?![\\d/.,])");
    /** Có đơn vị thì chắc chắn là số km, dù câu còn số tiền. */
    public static final Pattern KM_EXACT = Pattern.compile("(?<![\\d/.,])" + KM + " ?(?:km|cay|ki lo met)\\b");
    public static final Pattern THOUSANDS = Pattern.compile("\\d{1,3} ?(?:k|nghin|ngan)");
    public static final Pattern WITH_UNIT = Pattern.compile(".*\\d(?: ?(?:k|nghin|ngan))? ?(?:km|cay)\\b.*");
    public static final Pattern NOT_MINE = Pattern.compile("^(?:mai|mot|ngay)\\b.*\\bnhac\\b.*|.*\\b(?:xe bus|xe buyt|moi mua|toc do|km (?:mot|1|/) ?gio|cong ty|chay bo|nhac minh|nhac toi)\\b.*|^(?:do xang|gui xe|rua xe|di xe)\\b.*");
    public static final Pattern ASKS_REMINDER = Pattern.compile(".*\\b(?:nhac|dat lich|hen)\\b.*");
    public static final Pattern FLEET = Pattern.compile("^(?:nha (?:minh |toi )?co|minh co|them|quan ly(?: giup| gium)?(?: hai xe| ba xe)?:?|so xe:?) (.+?)(?: vao so xe)?$");
    public static final Pattern FLEET_SEPARATOR = Pattern.compile("(?iuU)\\s*,\\s*|\\s+(?:với|voi|và|va)\\s+");
    public static final Pattern NEXT_YEAR = Pattern.compile(".*\\bnam sau\\b.*");

    // ---- mốc theo km, theo tháng
    public static final Pattern EVERY_KM = Pattern.compile("^(?:cu |moi )?" + KM + " ?(?:km|cay)?(?: nua)?(?: thi| la| moi)? (?:thay|nhac|lam|bao|bao duong)(?: tiep| lai| minh| mot lan)*$");
    public static final Pattern EVERY_MONTHS = Pattern.compile("^(?:hoac )?(?:cu |moi )?(\\d{1,2}) thang\\b(?: mot lan)?.*");
    public static final Pattern COST = Pattern.compile("^(?:het|mat|ton) (\\d.*)$");
    public static final Pattern PAID_KIND = Pattern.compile("^(?:dong|nop|lam|mua) .+ (?:het|mat|ton) \\d.*$");
    public static final Pattern ODOMETER = Pattern.compile("^(?:gio |nay |hien |bay gio )?(?:no |xe )?(?:dang |duoc |chay duoc )?" + KM + " ?(?:km|cay)?(?: roi)?$");
    public static final Pattern WRONG_KM = Pattern.compile("^(?:a )?nham[, ]+" + KM + " ?(?:km|cay)?(?: moi dung)?$");
    public static final Pattern WHEN_AGAIN = Pattern.compile("^(?:khi nao|bao gio|luc nao) (?:thi )?(?:phai |can |nen )?(.+?)(?: lai| tiep)?$");
    public static final Pattern KM_LEFT = Pattern.compile("^con bao nhieu (?:km|cay)(?: nua)?$");
    public static final Pattern OTHER_KIND = Pattern.compile("^(?:the )?con (.+?)(?: thi sao)?$");
    public static final Pattern MONTHLY_KM = Pattern.compile("^(?:mot |moi )?thang (?:minh |toi |no )?chay (?:tam |khoang |chung )?" + KM + " ?(?:km|cay)?$");
    public static final Pattern ASK_MONTHLY = Pattern.compile("^(?:moi|hang) thang hoi (?:minh |toi )?(?:so )?km\\b.*");
    public static final Pattern DO_NOT_ASK = Pattern.compile("^(?:dung|khoi|thoi) hoi (?:so )?km(?: nua)?$");
    public static final Pattern DONE_AT = Pattern.compile("^(?:lam|sua|thay) o (?:(?:tiem|cho|gara|nha|cua hang)(?: cua)?(?: (?:anh|chi|chu|co|ong|ba|bac|em))? )?(.+)$");
    public static final Pattern JUST_DONE = Pattern.compile("^(?:moi |vua |da )*(.+?)(?: xong)?(?: roi)?$");

    // ---- giấy tờ theo ngày
    public static final Pattern BEFORE = Pattern.compile("^(?:thoi )?(?:nhac )?(?:truoc )?((?:\\d{1,2}|mot|hai|ba) (?:ngay|tuan|thang)(?: (?:voi|va|,) (?:\\d{1,2}|mot|hai|ba) (?:ngay|tuan|thang))*)(?: cho chac)?$");
    public static final Pattern SPAN = Pattern.compile("(\\d{1,2}|mot|hai|ba) (ngay|tuan|thang)");
    public static final Pattern RENEWED = Pattern.compile("^(?:da |moi )?gia han(?: roi)?[, ]*(?:them )?(?:(\\d|mot|hai|ba) (nam|thang))?$");
    public static final Pattern EXPIRED = Pattern.compile("^(?:da )?het han chua$|^con han khong$");
    public static final Pattern OTHER_PAPER = Pattern.compile("^(?:con |them )?(.+?) (?:thi |la |han |het han )*(\\d{1,2}/\\d{1,2}(?:/\\d{4})?)$");
    public static final Pattern CORRECT_DATE = Pattern.compile("^(?:a |nham[, ]+)?(\\d{1,2}/\\d{1,2}(?:/\\d{4})?)(?: chu khong phai .*| moi dung)$");
    public static final Pattern SOON = Pattern.compile("^(?:xe )?(?:co )?(?:nhung )?giay to (?:gi|nao)?(?: cua xe)?(?: )?sap het han(?: khong)?$|^xe co (?:nhung )?giay to gi sap het han$");
    public static final Pattern PHOTO = Pattern.compile("^luu anh .*(?:duoc khong|khong)$");
    public static final Pattern FINISHED = Pattern.compile("^xong (?:vu |viec )?(.+?)(?: roi)?$");

    // ---- nhiều xe
    public static final Pattern SELECT = Pattern.compile("^(?:la )?(.+?)(?: ay| do| nhe)?$");
    public static final Pattern WHICH_DUE = Pattern.compile("^xe nao (?:sap )?(?:toi han|den han|can|phai) (.+)$");
    public static final Pattern SOLD = Pattern.compile("^(?:minh |da )?ban (.+?) roi\\b.*|^(?:bo|xoa) (.+?) (?:khoi|ra khoi) so xe$");
    public static final Pattern COST_QUERY = Pattern.compile("^(?:da )?ton cho (.+?) (?:het )?bao nhieu(?: tien)?(?: roi)?$");
    public static final Pattern OTHER_VEHICLE = Pattern.compile("^(?:the )?(?:con )?(?:cai|chiec|xe|con) kia(?: thi sao)?$");
    public static final Pattern PLATE = Pattern.compile("^(.+?) (?:bien so|bks|bien)(?: la)?(?: duoi)? ([\\p{L}\\d.\\- ]+)$");
    public static final Pattern LENT = Pattern.compile("^(.+?) muon (.+?)(?: roi)?$");

    private VehiclePatterns() {
    }

    public static final Pattern ABOUT_NOW = Pattern.compile("(?:gio|nay|hien|bay gio|no|xe)\\b.*");
}
