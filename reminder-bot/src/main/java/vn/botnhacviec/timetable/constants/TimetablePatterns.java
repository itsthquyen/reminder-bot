package vn.botnhacviec.timetable.constants;

import java.util.regex.Pattern;

/** Mẫu câu về thời khóa biểu và ca làm, viết trên câu đã bỏ dấu trừ khi ghi khác. */
public final class TimetablePatterns {

    private static final String DAY = "(?:thu (?:hai|ba|tu|nam|sau|bay|[2-7])|t[2-7]|chu nhat|cn)";
    private static final String PLACE_CODE = "(?:[a-z]\\d{1,3}(?:\\.\\d{1,3})?|phong [\\p{L}\\d. ]+|hoi truong[\\p{L} ]*|san [\\p{L} ]+|lab [\\p{L}\\d]+)";

    // ---- khai báo
    public static final Pattern DAY_NUMBERS = Pattern.compile("(?<![\\d/.-])([2-7](?:\\s*[-,]\\s*[2-7]){1,5})(?![\\d/-]|\\s*(?:h|gio|k|tr)\\b)");
    public static final Pattern DAYS = Pattern.compile("\\b" + DAY + "(?:(?:\\s*,\\s*|\\s+va\\s+|\\s+voi\\s+|\\s+)" + DAY + ")*\\b");
    public static final Pattern ONE_DAY = Pattern.compile("\\b(?:thu (hai|ba|tu|nam|sau|bay|[2-7])|t([2-7])|(chu nhat|cn))\\b");
    public static final Pattern CLASS_WORDS = Pattern.compile(".*(?:\\b(?:thoi khoa bieu|tkb|lich hoc|mon|lop|tiet)\\b|\\bhoc (?!phi|bong|bu\\b|sinh)).*");
    public static final Pattern HEADER = Pattern.compile("^(?:(?:day la |them vao |ghi )?(?:thoi khoa bieu|tkb|lich hoc)(?: hoc)?(?: ky nay| cua (?:minh|toi)| co(?! so)| tuan nay)*[: ]*|(?:minh|toi) co (?:lop|mon|tiet) |(?:mon|lop) )+");
    public static final Pattern SUBJECT_EDGE = Pattern.compile("(?iuU)^(?:(?:học|hoc|môn|mon|lớp|lop|có|co|lúc|luc|vào|vao|thì|thi|thêm|them|vào thời khóa biểu)\\s+|[,;:. ]+)+|(?:\\s+(?:lúc|luc|vào|vao|ở|o|tại|tai|thì|thi|nữa|nua|hôm|hom|phòng|phong|hằng tuần|hang tuan)|[,;:. ]+)+$");
    public static final Pattern PLACE = Pattern.compile("(?:\\b(?:o|tai|phong) )?\\b(" + PLACE_CODE + ")\\s*$|\\b(?:phong|o|tai) ([\\p{L}\\d. ]+)$");
    public static final Pattern NOT_A_CLASS = Pattern.compile("^(?:nhac|dat lich|dong|mua|tra|chi|xoa|huy|bo|nghi|hoc bu)\\b.*|.*\\b(?:nhac (?:minh|toi|em|hoc|di|nho|lam)|hoc phi|la so nha|diem)\\b.*");
    public static final Pattern PART_SEPARATOR = Pattern.compile("\\s*;\\s*");
    public static final Pattern COMMA = Pattern.compile("\\s*,\\s*");

    // ---- ca làm
    public static final Pattern SHIFT = Pattern.compile("\\b(ca (?:sang|chieu|toi|dem|gay|hanh chinh|\\d))\\b");
    public static final Pattern SHIFT_WORDS = Pattern.compile("^(?:tuan nay |tu mai |thang nay )?(?:minh |toi )?(?:di )?(?:lam|truc)\\b.*|^lich (?:lam|truc|truc ca)\\b.*");
    public static final Pattern SHIFT_FROM = Pattern.compile("\\btu (" + DAY + ")\\b");
    public static final Pattern SHIFT_OFF = Pattern.compile("\\bnghi (" + DAY + "(?:[, ]+(?:va )?" + DAY + ")*)");
    public static final Pattern SHIFT_SWAP = Pattern.compile("^(.+?) (?:doi|chuyen) sang (ca (?:sang|chieu|toi|dem|gay|hanh chinh|\\d))(?: (?:voi|cung) (.+))?$");
    public static final Pattern SHIFT_ROTATE = Pattern.compile("^(?:hai|2) tuan (?:dao|doi|xoay) ca (?:mot|1) lan$|^(?:dao|xoay) ca (?:hai|2) tuan (?:mot|1) lan$");
    public static final Pattern SHIFT_QUERY = Pattern.compile("^(.+?) (?:minh |toi )?(?:lam |truc )?ca (?:gi|nao|may)$|^(.+?) (?:minh |toi )?(?:co )?(?:phai )?(?:truc|di lam|lam)(?: ca)?(?: nao)? khong$");
    public static final Pattern SHIFT_COVERED = Pattern.compile("^(.+?) (?:truc|lam) (?:thay|ho|giup)(?: (?:minh|toi))? (.+)$");
    public static final Pattern WAKE_BEFORE = Pattern.compile("^nhac (?:minh |toi )?(?:day |thuc day )?truoc (?:ca |gio lam )(\\d{1,3}) phut$");

    // ---- chỉnh môn đang nói tới
    public static final Pattern BEFORE = Pattern.compile("^(?:nhac |bao )?(?:minh |toi )?truoc (?:gio hoc |moi buoi )?(\\d{1,3}) phut$");
    public static final Pattern UNTIL = Pattern.compile("^hoc (?:toi|den)(?: het)?(?: ngay)? (\\d{1,2}/\\d{1,2}(?:/\\d{4})?)$");
    public static final Pattern ENDS_ABOUT = Pattern.compile("^(?:ky nay|mon nay|hoc ky nay) (?:ket thuc|het|xong).*");
    public static final Pattern NEW_PLACE = Pattern.compile("^(?:phong )?(?:doi|chuyen)(?: phong)? (?:sang|qua|thanh) (?:phong (?=[a-z]\\d))?(.+?)(?: roi)?$|^(?:hoc )?(?:o )?phong (.+)$");
    public static final Pattern TEACHER = Pattern.compile("^(?:co|thay|giang vien) (.+?) day(?: mon nay)?$");
    public static final Pattern EVERY_TWO_WEEKS = Pattern.compile("^(?:hai|2) tuan (?:moi )?(?:hoc )?(?:mot|1) (?:lan|buoi)$");
    public static final Pattern PARITY = Pattern.compile("^(?:chi )?tuan (chan|le)(?: thoi)?$");
    public static final Pattern ONLINE = Pattern.compile("^hoc (?:online|truc tuyen|qua mang)\\b.*");
    public static final Pattern SAVE = Pattern.compile("^(?:luu|luu di|luu het|ok luu(?: het)?|u luu di|dung roi|chuan(?: roi)?|ok)$");
    public static final Pattern NOT_SURE = Pattern.compile("^(?:khoan[, ]*)?(?:chua chac[, ]*)?(?:dung|khoi|khong) luu$");
    public static final Pattern CORRECT_TIME = Pattern.compile("^(?:a )?(.+?)(?: moi dung| chu)$");
    public static final Pattern CHANGE_FOR_GOOD = Pattern.compile("^(?:tu (?:tuan sau|gio|nay) )?doi han (?:sang|qua) (.+)$");
    public static final Pattern SAME_TIME = Pattern.compile("^them (?:luon )?(?:mon )?(.+?) cung gio (?:do|nay)(?: hom| vao)? (" + DAY + ")$");
    public static final Pattern EACH_DAY = Pattern.compile("([\\p{L}][\\p{L} ]*?) (?:thi )?(" + DAY + ")");
    public static final Pattern ALL_AT = Pattern.compile("^(.+), (?:deu|cung) (.+)$");
    public static final Pattern ADD = Pattern.compile("^them\\b.*");
    public static final Pattern REMOVE = Pattern.compile("^(?:bo|xoa|huy) (?:mon |lop )?(.+?) (?:khoi|ra khoi) (?:lich|thoi khoa bieu|tkb)$|^(?:bo|xoa) mon (.+)$");
    public static final Pattern CLEAR = Pattern.compile("^(?:het ky(?: roi)?[, ]*)?xoa (?:het|ca|toan bo)(?: ca)? (?:thoi khoa bieu|tkb|lich hoc)$");

    // ---- nghỉ, học bù
    public static final Pattern OFF_DAY = Pattern.compile("^(.+?) (?:thay |co |truong |lop )?(?:cho |duoc |moi )*nghi(?: hoc)?$|^nghi (?:hoc )?(hom nay|mai|ngay mai|ngay kia|" + DAY + ")$");
    public static final Pattern OFF_SUBJECT = Pattern.compile("^nghi (?:buoi |mon |tiet )?(.+?) (tuan nay|tuan sau|hom nay|mai|ngay kia|" + DAY + ")$");
    public static final Pattern OFF_RANGE = Pattern.compile("^nghi (?:tet |le |he )?tu (\\d{1,2}/\\d{1,2}(?:/\\d{4})?) (?:toi|den) (\\d{1,2}/\\d{1,2}(?:/\\d{4})?)$");
    public static final Pattern MAKE_UP = Pattern.compile("^hoc bu (?:mon )?(.+)$");
    public static final Pattern MOVE_ONCE = Pattern.compile("^(tuan nay|hom nay|mai|ngay kia|" + DAY + ") (?:doi|chuyen) (.+?) sang (.+)$");
    public static final Pattern UNSKIP = Pattern.compile("^(?:thoi )?(?:buoi (?:do|nay) )?van (?:hoc|di hoc|day)(?: binh thuong)?$");
    public static final Pattern WRONG_DAY = Pattern.compile("^(?:a )?nham[, ]+(.+?)(?: moi nghi| moi dung| co)*$");

    // ---- hỏi
    public static final Pattern DAY_QUERY = Pattern.compile("^(.+?) (?:minh |toi )?(?:hoc (?:nhung )?(?:gi|mon gi|mon nao)|co (?:tiet|lop|hoc|buoi hoc)(?: nao| gi)? khong)$|^(.+?) (?:minh )?(?:may gio (?:vao |di )?hoc|hoc (?:luc )?may gio)$");
    public static final Pattern OFF_QUERY = Pattern.compile("^(.+?) (?:duoc |co )?(?:nghi|nghi hoc)(?: a| khong| ha)$");
    public static final Pattern THEN_DAY = Pattern.compile("^(?:the |con |the con |vay )+(.+?)(?: thi sao)?$");
    public static final Pattern WEEK_LEFT = Pattern.compile("^tuan nay (?:minh )?con (?:may|bao nhieu) (?:buoi|tiet)(?: (.+))?$");
    public static final Pattern WHICH_DAY = Pattern.compile("^(?:hom|ngay|thu|bua) nao (?:minh )?(?:hoc|co) (.+)$|^(.+?) (?:hoc )?(?:hom|thu|ngay) nao$");
    public static final Pattern NEXT = Pattern.compile("^buoi (.+?) (?:gan nhat|toi|tiep theo|sau) (?:la )?(?:khi nao|hom nao|bao gio|ngay nao)$");
    public static final Pattern LIST = Pattern.compile("^(?:cho )?(?:minh )?xem (?:ca |lai |het )?(?:thoi khoa bieu|tkb|lich hoc)$|^(?:thoi khoa bieu|tkb|lich hoc)(?: cua minh| tuan nay)?$");
    public static final Pattern WEEK_QUERY = Pattern.compile("^tuan (nay|sau) (?:minh )?hoc (?:nhung )?(?:mon )?(?:gi|nao)$");
    public static final Pattern WHERE = Pattern.compile("^(?:hoc )?(?:o )?phong nao$|^(?:hoc )?o dau$");
    public static final Pattern FREE = Pattern.compile("^(.+?) (?:minh )?(?:ranh|trong) (?:luc nao|gio nao|may gio|khong)$");
    public static final Pattern WEEKEND = Pattern.compile("cuoi tuan(?: nay)?");

    private TimetablePatterns() {
    }
}
