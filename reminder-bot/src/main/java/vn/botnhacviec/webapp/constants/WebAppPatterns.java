package vn.botnhacviec.webapp.constants;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Mẫu câu hỏi về trang web và cách cài, viết trên câu đã bỏ dấu. */
public final class WebAppPatterns {

    private static final String DEVICE = "(iphone|ipad|android|samsung|oppo|xiaomi|vivo|may tinh|laptop|mac|dien thoai)";
    private static final String PAGE = "(thu chi|lich|ghi chu|bieu do|vi|nhac viec|danh sach di cho|so no|cai dat)";
    private static final String BROWSER = "(chrome|safari|coc coc|edge|firefox)";

    public static final Pattern INSTALL = Pattern.compile("^cai app (?:tren|cho|vao) " + DEVICE + "(?: the nao| sao| lam sao)?$|^co (?:ung dung|app) (?:cho|tren) " + DEVICE + "(?: khong)?$|^dua (?:trang )?web ra man hinh " + DEVICE + ".*|^tai app o dau\\b.*?(?:" + DEVICE + ")?$|^cai (?:trang web|web) (?:nhu app|thanh app).*");
    public static final Pattern INSTALLED = Pattern.compile("^(?:minh |toi )?(?:da )?(?:cai|mo|them)(?: app| web| ung dung)+ (?:tren|ra|vao)(?: man hinh)? " + DEVICE + " (?:roi|ma)(?: ma)?$|^da them web ra man hinh " + DEVICE + "$");
    public static final Pattern OPEN_PAGE = Pattern.compile("^(?:gui (?:minh |toi )?|mo |xem |mo thang )(?:trang )?" + PAGE + "(?: (?:tren|o|bang) (?:web|" + DEVICE + "))?$");
    public static final Pattern NEEDS_WEB_WORD = Pattern.compile(".*\\b(?:trang|web|mo thang|" + DEVICE + ")\\b.*");

    public static final Pattern USE_BROWSER = Pattern.compile("^(?:minh |toi )?(?:dung|xai) " + BROWSER + "$");
    public static final Pattern OTHER_DEVICE = Pattern.compile("^(?:con )?" + DEVICE + " (?:thi sao|thi the nao)$");
    public static final Pattern LINK = Pattern.compile("^gui (?:link|duong dan)(?: di| cho minh| web)?$");
    public static final Pattern LOGIN = Pattern.compile("^(?:cach )?dang nhap (?:sao|the nao|lam sao|o dau)$|^ma dang nhap (?:dau|o dau)$");
    public static final Pattern RESET = Pattern.compile("^quen (?:mat khau|pass)(?: roi| mat roi)?$");
    public static final Pattern RENEW = Pattern.compile("^(?:link|duong dan) (?:bi )?het han(?: roi)?$");
    public static final Pattern DONE = Pattern.compile("^(?:cai|them) (?:xong|duoc) roi$");
    public static final Pattern PREVIOUS_MONTH = Pattern.compile("^thang truoc co$|^(?:xem )?thang truoc$");
    public static final Pattern EXCEL = Pattern.compile("^(?:tai|xuat)(?: ve| ra)? (?:file )?excel$");
    public static final Pattern PRINT = Pattern.compile("^in ra (?:giay|pdf)$|^(?:tai|xuat)(?: ve| ra)? (?:file )?pdf$");
    public static final Pattern ANOTHER_PAGE = Pattern.compile("^(?:the )?con " + PAGE + "$");
    public static final Pattern SEND_TO = Pattern.compile("^gui cho .+ xem(?: voi)?$");
    public static final Pattern LATER = Pattern.compile("^(?:de )?(?:lat|chut|ti)(?: nua)?(?: minh)? (?:mo|xem)$");
    public static final Pattern LOGOUT_ALL = Pattern.compile("^dang xuat (?:het |tat ca |khoi )?(?:cac |moi |tat ca )?(?:may|thiet bi|noi)(?: khac)?$");
    public static final Pattern LOST = Pattern.compile("^(?:bi )?mat (?:dien thoai|may)(?: roi)?$");
    public static final Pattern SESSIONS = Pattern.compile("^(?:dang )?dang nhap (?:o )?(?:nhung |may )?(?:may|noi|thiet bi)(?: nao)?$");

    /** Câu hỏi thường gặp → chủ đề. Đọc theo thứ tự. */
    public static final Map<Pattern, String> TOPICS = new LinkedHashMap<>();

    static {
        topic("no_button", "^(?:khong|ko) thay nut (?:cai|them).*");
        topic("store", "^co tren (?:app store|ch play|google play|kho ung dung)(?: khong)?$");
        topic("price", "^co (?:mat|ton) (?:tien|phi) khong$|^mien phi (?:khong|ha)$");
        topic("size", "^(?:nang|dung luong)(?: la)? bao nhieu$");
        topic("uninstall", "^(?:go|xoa)(?: app| ung dung)?(?: ra)? (?:the nao|sao|lam sao)$");
        topic("other_device", "^cai cho may .+ duoc khong$");
        topic("telegram", "^co can (?:mo )?(?:telegram|tele|zalo) nua khong$");
        topic("troubleshoot", "^van (?:khong|chua) (?:duoc|vao duoc|cai duoc)$|^man hinh trang (?:xoa|tinh|bong)$|^(?:app|trang)(?: web)? (?:bi )?(?:loi|treo|do)$");
        topic("account", "^dung chung tai khoan (?:voi )?(?:bot)?(?: ha| a| khong)?$");
        topic("requirement", "^may (?:cu|doi cu) (?:co )?(?:chay|dung|cai) duoc khong$");
        topic("offline", "^(?:mat|khong co|het) mang (?:co )?(?:xem|dung|chay) duoc khong$");
        topic("refresh", "^sao du lieu cu (?:vay|the)?$|^(?:sao )?du lieu (?:khong|chua) moi$");
        topic("push", "^co (?:bao )?thong bao khong$");
        topic("lock", "^cho (?:nguoi khac|ai do) muon may (?:co )?.*");
        topic("font", "^chu (?:nho|be)(?: qua)?$");
        topic("dark", "^co (?:che do|nen) (?:toi|den) khong$");
        topic("update", "^cap nhat (?:ban moi|app)(?: sao| the nao)?$");
        topic("sync", "^xem .+ tren app khac (?:voi )?.*|^sua tren (?:web|app) (?:thi )?bot co biet khong$|^(?:web|app) va (?:bot|chat) co (?:khop|giong) nhau khong$");
        topic("chat", "^xem trong chat (?:luon )?duoc khong$");
        topic("link", "^link nay (?:xai|dung) duoc may lan$");
    }

    private static void topic(String name, String pattern) {
        TOPICS.put(Pattern.compile(pattern), name);
    }

    private WebAppPatterns() {
    }

    public static final Pattern APPLE_PHONE = Pattern.compile("iphone|ipad");
    public static final Pattern COMPUTER = Pattern.compile("may tinh|laptop|mac");
}
