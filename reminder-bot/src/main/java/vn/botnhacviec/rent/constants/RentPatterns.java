package vn.botnhacviec.rent.constants;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Mẫu câu tiền trọ, viết trên câu đã bỏ dấu. */
public final class RentPatterns {

    /** Số tiền hoặc con số: 3.500 · 3tr2 · 4 nghìn · 100k. */
    private static final String AMOUNT = "(\\d[\\d.]*(?:,\\d+)?(?: ?(?:trieu|tr|nghin|ngan|cu|k|dong|d)(?![a-z])| ?(?:trieu|tr|k)(?=\\d))?(?:\\d{1,3}(?![\\d.])| ruoi)?)";
    private static final String NUMBER = "(\\d{1,3}(?:\\.\\d{3})+|\\d{1,6})(?![\\d.]*\\d| ?(?:k|tr|trieu|nghin|ngan)\\b)";
    private static final String UNIT = "(?: ?(?:mot|moi|1|/) ?";

    // ---- khai báo phòng
    public static final Pattern ROOM = Pattern.compile("^(tinh tien tro(?: giup| ho| gium)*(?: minh| toi)?[, :]+|tien |(?:minh|toi) (?:dang )?thue |)(phong tro|phong minh|phong \\d{1,4}|can ho|nha thue|nha tro|phong|tro)[:,]?( gia)? " + AMOUNT + "(.*)$");
    public static final Pattern A_MONTH = Pattern.compile("^ ?(?:/|(?:mot|moi|1) ?)thang.*");
    public static final Pattern SPLIT_EXPENSE = Pattern.compile("\\bchia\\b");

    // ---- điều khoản; mẫu đứng trước được đọc trước
    public static final Map<Pattern, RentField> TERMS = new LinkedHashMap<>();
    static {
        TERMS.put(Pattern.compile("(?:thang truoc )?so (?:dien )?(?:cu|dau|dau ky)(?: la)? " + NUMBER), RentField.OLD_ELECTRIC);
        TERMS.put(Pattern.compile("thang truoc (?:la )?so dien(?: la)? " + NUMBER), RentField.OLD_ELECTRIC);
        TERMS.put(Pattern.compile("(?:thang truoc so nuoc|so nuoc (?:cu|dau))(?: la)? " + NUMBER), RentField.OLD_WATER);
        TERMS.put(Pattern.compile("(?:chi )?so dien(?: thang nay| moi)?(?: la)? " + NUMBER), RentField.ELECTRIC);
        TERMS.put(Pattern.compile("dien thang nay(?: la)? " + NUMBER), RentField.ELECTRIC);
        TERMS.put(Pattern.compile("so nuoc(?: thang nay| moi)?(?: la)? " + NUMBER), RentField.WATER);
        TERMS.put(Pattern.compile("nuoc (?:tinh )?theo khoi[, ]+" + AMOUNT + "(?: (?:mot|moi) khoi)?"), RentField.WATER_PRICE);
        TERMS.put(Pattern.compile("(?:tien )?nuoc(?: gia| la)? " + AMOUNT + UNIT + "(?:khoi|m3))"), RentField.WATER_PRICE);
        TERMS.put(Pattern.compile("(?:tien )?nuoc(?: gia| la)? " + AMOUNT + UNIT + "(?:nguoi|dau nguoi))"), RentField.WATER_PER_PERSON);
        TERMS.put(Pattern.compile("(?:tien |gia )?dien(?: gia| la)? " + AMOUNT + UNIT + "(?:so|ky|ki|kwh|chu))"), RentField.ELECTRIC_PRICE);
        TERMS.put(Pattern.compile("(?:phi )?dich vu " + AMOUNT), RentField.SERVICE_FEE);
        TERMS.put(Pattern.compile("(?:tien )?(?:mang|internet|wifi) " + AMOUNT), RentField.INTERNET);
        TERMS.put(Pattern.compile("(?:tien )?rac " + AMOUNT), RentField.TRASH);
        TERMS.put(Pattern.compile("(?:da )?(?:dat )?coc " + AMOUNT + "(?: roi)?"), RentField.DEPOSIT);
        TERMS.put(Pattern.compile("dong(?: tien)?(?: vao)? ngay (\\d{1,2})(?: (?:hang|moi) thang)?"), RentField.DUE_DAY);
        TERMS.put(Pattern.compile("(?:co |o )?(\\d{1,2}) nguoi(?: o)?"), RentField.PEOPLE);
    }
    /** “Điện 1.250” có thể là giá hoặc số công tơ, phải nhìn phòng đã khai gì. */
    public static final Pattern PLAIN_ELECTRIC = Pattern.compile("(?:tien )?dien(?: la)? " + AMOUNT);
    public static final Pattern PLAIN_WATER = Pattern.compile("(?:tien )?nuoc(?: la)? " + AMOUNT);
    public static final Pattern CONNECTIVES = Pattern.compile("[,;:. ]|\\b(?:va|roi|la|thi|voi|con)\\b");

    /** 3k8. */
    public static final Pattern THOUSAND_AND = Pattern.compile("^(\\d{1,3}) ?k ?(\\d)$");

    // ---- sửa, người ở
    public static final Pattern CORRECT = Pattern.compile("^(?:a )?(?:nham[, ]+)?(?:la )?" + AMOUNT + "(?: moi dung)?$");
    public static final Pattern PEOPLE = Pattern.compile("^(?:phong )?co (\\d{1,2}) nguoi ?: ?(.+)$");
    public static final Pattern NEXT_RENT = Pattern.compile("^thang sau (?:tang|giam|len|xuong)(?: len| xuong| con| thanh)? " + AMOUNT + "$");
    public static final Pattern LANDLORD = Pattern.compile("^chu (?:tro|nha) (?:ten |la )(.+)$");
    public static final Pattern REMIND_BEFORE = Pattern.compile("^nhac (?:minh |toi )?truoc (\\d{1,2}) ngay$");
    /** Đọc trên chữ gốc: “mình” là người đang nhắn, “Minh” là tên người. */
    public static final Pattern SELF = Pattern.compile("^(?:[Mm]ình|minh|[Tt]ôi|toi|tui|tớ|em|anh|chị)$");
    public static final Pattern AGREED = Pattern.compile("^(?:luu|dung|dung roi|ok|oke|duoc|chuan)(?: di| roi| lai| nhe)*$");

    // ---- tính, chia
    public static final Pattern TOTAL = Pattern.compile("^(?:(?:tien (?:tro|phong|nha) )?thang nay (?:het |tong )?(?:bao nhieu|may)(?: tien)?|tong (?:cong )?bao nhieu|tinh (?:tien )?(?:di|phong|tro)?)$");
    public static final Pattern TOTAL_DIRECT = Pattern.compile("^(?:tinh )?tien (?:tro|phong) thang nay(?: (?:het )?bao nhieu)?$");
    public static final Pattern SPLIT = Pattern.compile("^(?:moi nguoi (?:het |tra |dong )?bao nhieu(?: tien)?|chia(?: tien)?(?: tro| phong| ra)?(?: di)?|chia deu(?: di)?)$");
    public static final Pattern SPLIT_DIRECT = Pattern.compile("^chia tien (?:tro|phong)$");
    public static final Pattern USED = Pattern.compile("^(?:thang nay )?(?:dung|xai)(?: het)? (\\d{1,4}) (?:so|ky|ki|kwh)(?: dien)?$");
    public static final Pattern HALF = Pattern.compile("^(.+?) ve que nua thang(?:[, ]+(?:thi )?tinh (?:mot )?nua(?: thoi)?)?$|^(.+?) tinh (?:mot )?nua(?: thoi)?$");
    public static final Pattern FROM_DAY = Pattern.compile("^(.+?) (?:moi )?(?:vao o|don vao|vao|den o|o) tu (?:ngay|mung|mong) (\\d{1,2})$");
    public static final Pattern EXTRA = Pattern.compile("^(?:may lanh|dieu hoa|may giat|tu lanh) phong (.+?) (?:xai|dung) rieng[, ]+them " + AMOUNT + "$");

    // ---- tiền đưa
    public static final Pattern CREATE_DEBTS = Pattern.compile("^ghi no (?:tung nguoi|moi nguoi|ca phong)(?: di| luon)?$");
    public static final Pattern QR_FOR = Pattern.compile("^tao (?:ma )?qr cho (.+)$");
    public static final Pattern LANDLORD_PAID = Pattern.compile("^(?:minh |toi )?(?:da )?(?:dong|tra|chuyen|dua)(?: tien)?(?: phong| nha)? cho chu(?: nha| tro)?(?: roi)?$");
    public static final Pattern PERSON_PAID = Pattern.compile("^(.+?) (?:da )?(?:dua|dong|chuyen|gui|tra)(?: tien)?(?: phong| tro)?(?: roi)$");
    public static final Pattern UNPAID = Pattern.compile("^(?:con )?ai chua (?:dua|dong|tra|chuyen)(?: tien)?(?: phong| tro)?$");

    // ---- hỏi
    public static final Pattern COMPARE = Pattern.compile("^sao thang nay (?:cao|nhieu|dat)(?: the| vay| qua)*$");
    public static final Pattern SHARE = Pattern.compile("^gui (?:bang tinh|bang|chi tiet)(?: nay)? cho (?:ca phong|moi nguoi)$");
    public static final Pattern PREVIOUS_TOTAL = Pattern.compile("^thang truoc (?:het |tong )?bao nhieu(?: tien)?$");
    public static final Pattern PREVIOUS_ELECTRIC = Pattern.compile("^thang truoc (?:xai|dung|het) (?:may|bao nhieu) (?:so|ky|ki)(?: dien)?$");
    public static final Pattern DUE = Pattern.compile("^(?:khi nao|bao gio|ngay nao|ngay may)(?: thi)? (?:phai )?dong(?: tien)?$");
    public static final Pattern YEAR = Pattern.compile("^tu dau nam (?:den gio |toi gio )?(?:het )?bao nhieu(?: tien)?(?: nha| phong| tro)?$");
    public static final Pattern PRICE = Pattern.compile("^(?:don )?gia dien (?:dang |hien )?(?:la )?bao nhieu$");
    public static final Pattern EDIT_PREVIOUS = Pattern.compile("^sua so (?:dien )?thang truoc (?:thanh|la|lai la) " + NUMBER + "$");
    public static final Pattern PHOTO = Pattern.compile("^(?:xem |cho xem )?anh cong to.*$|^xem anh .*cong to.*$");
    public static final Pattern REMOVE = Pattern.compile("^(?:don di roi[, ]+)?xoa phong(?: nay| tro)?$");
    public static final Pattern METER_REPLACED = Pattern.compile("^(?:moi |vua )?thay cong to(?: moi| roi)?$");

    private RentPatterns() {
    }
}
