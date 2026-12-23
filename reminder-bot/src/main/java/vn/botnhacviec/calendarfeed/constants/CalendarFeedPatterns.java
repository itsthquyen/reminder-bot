package vn.botnhacviec.calendarfeed.constants;

import java.util.regex.Pattern;

/** Mẫu câu nối lịch điện thoại, viết trên câu đã bỏ dấu. */
public final class CalendarFeedPatterns {

    private static final String DEVICE = "(?:iphone|ipad|samsung|android|google calendar|lich google|google|outlook|may tinh bang|may tinh|(?:lich )?dien thoai(?: [\\p{L}]+){0,2}|may)";

    public static final Pattern ADD_ONE = Pattern.compile("^(?:luu|them|bo|cho|day)(?: cai nay| cai do| lich nay| no)? (?:vao|sang|len|qua) (" + DEVICE + "|lich)(?: luon| duoc khong)?$|^(?:cho (?:minh|toi)|gui)(?: xin)? file lich(?: cai nay| nay)?$");
    public static final Pattern SHARE_ONE = Pattern.compile("^gui lich (?:nay|do) cho (.+)$");
    public static final Pattern RECURRING_TOO = Pattern.compile("^(?:va )?ca (?:cai|lich) lap lai nua$");
    public static final Pattern EXPORT_WEEK = Pattern.compile("^xuat (?:het |tat ca )?(?:cac )?lich(?: cua)? tuan nay(?: ra)?$");
    public static final Pattern ON_DEVICE = Pattern.compile("^(?:cai (?:do|nay)|lich) (?:co )?(?:hien|len|vao)(?: tren| vao)? (?:" + DEVICE + ") (?:chua|khong)$");
    public static final Pattern LEAVE = Pattern.compile("^(?:thoi )?de trong bot(?: thoi)?$");

    public static final Pattern CONNECT = Pattern.compile("^(?:noi|ket noi|dong bo) (?:bot|lich)(?: bot)? (?:voi|sang|qua|vao|len) (" + DEVICE + ")(?: di)?$|^(?:minh |toi )?muon xem lich tren (" + DEVICE + ")$|^lam sao (?:de )?(?:xem |cho )?lich (?:hien )?(?:tren|len) (" + DEVICE + ")$|^dong bo (" + DEVICE + ")$");
    public static final Pattern GIVE_LINK = Pattern.compile("^(?:cho|gui)(?: (?:minh|toi))?(?: xin)? (?:duong dan|link)(?: lich)?$");
    public static final Pattern LINK_AGAIN = Pattern.compile("^gui lai (?:link|duong dan)(?: lich)?\\b.*");
    public static final Pattern TITLES_OFF = Pattern.compile("^chi hien (?:chu )?ban\\b.*|^dung hien (?:noi dung|ten viec)$");
    public static final Pattern TITLES_ON = Pattern.compile("^hien (?:day du|het|ca)(?: ten viec| noi dung)?$");
    public static final Pattern ROTATE = Pattern.compile("^(?:bi )?lo (?:link|duong dan)\\b.*|^doi (?:link|duong dan)(?: lich)?(?: khac| moi)?$");
    public static final Pattern REVOKE = Pattern.compile("^(?:tat|ngat|huy) (?:noi|dong bo|ket noi) lich(?: di)?$|^(?:thoi )?huy (?:link|duong dan)(?: (?:do|nay|lich))?(?: di)?$");
    public static final Pattern TIMETABLE = Pattern.compile("^(?:cho |them )?ca (?:thoi khoa bieu|lich hoc|ca lam) vao(?: luon)?$");
    public static final Pattern NO_MEDICINE = Pattern.compile("^dung (?:cho|dua) (?:lich )?(?:uong )?thuoc vao(?: lich)?$");
    public static final Pattern STATUS = Pattern.compile("^(?:kiem tra (?:giup )?)?(?:con |dang )?noi (?:khong|chua|may may)$|^(?:kiem tra giup )?con noi khong$|^kiem tra (?:giup )?con noi (?:khong|chua)$");
    public static final Pattern LAST_READ = Pattern.compile("^lan cuoi (?:cap nhat|doc|dong bo) (?:khi nao|luc nao|la khi nao)$");
    public static final Pattern DONE = Pattern.compile("^(?:da )?(?:dan|them|lam)(?: link)?(?: vao .+)?(?: xong)? roi$|^xong(?: roi)?$|^them vao .+ xong roi$");
    public static final Pattern ONLY_WORK = Pattern.compile("^chi cho xem lich (?:cong viec|lam)$");
    public static final Pattern PAUSE = Pattern.compile("^tam (?:ngung|dung|tat) (?:toi|den) .+$");

    public static final Pattern HELP_DELAY = Pattern.compile("^sao (?:them|noi|dan) roi ma chua (?:thay|co|hien)$|^bao lau (?:thi )?(?:cap nhat|hien)(?: mot lan)?$|^tren may van con lich .+|^sao van con .+");
    public static final Pattern HELP_ONE_WAY = Pattern.compile("^sao sua (?:tren|o) .+ ma bot (?:khong|chua) (?:doi|sua|biet)$");
    public static final Pattern HELP_LUNAR = Pattern.compile("^co (?:ca )?lich am khong$");
    public static final Pattern HELP_PRIVACY = Pattern.compile("^ai co link cung xem duoc(?: a| ha)?$|^co so lo khong$");
    public static final Pattern HELP_SHARE = Pattern.compile("^may .+ xem chung duoc khong$");
    public static final Pattern HELP_DEVICE = Pattern.compile("^(?:mo|them) (?:tren|vao) (.+?) thi sao$");
    public static final Pattern HELP_ERROR = Pattern.compile("^(?:no )?bao (?:link )?(?:bi )?loi(?: link)?$|^link (?:bi )?(?:loi|hong)$");
    public static final Pattern HELP_TIMEZONE = Pattern.compile("^gio bi lech\\b.*|^lech (?:gio|\\d+ tieng)$");
    public static final Pattern HELP_DUPLICATE = Pattern.compile("^bi (?:trung|lap)\\b.*");
    public static final Pattern HELP_NEW_DEVICE = Pattern.compile("^doi (?:dien thoai|may) moi\\b.*");
    public static final Pattern HELP_REMOVE = Pattern.compile("^(?:go|xoa|bo) ra khoi .+ (?:the nao|sao|lam sao)$");

    private CalendarFeedPatterns() {
    }
}
