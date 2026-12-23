package vn.botnhacviec.linkdigest.constants;

import java.util.regex.Pattern;

/** Mẫu câu về đường link. Câu có link phải đọc trên chữ gốc vì link phân biệt hoa thường. */
public final class LinkPatterns {

    public static final Pattern URL = Pattern.compile("(?i)\\b(?:https?|file|ftp)://[^\\s<>\"“”]+");
    public static final String PLACE = "\u0001";

    // ---- câu đã thay link bằng PLACE và bỏ dấu
    public static final Pattern READ = Pattern.compile("^(?:(?:bot |ban )?(?:tom tat|doc|doc va tom tat|xem|tom luoc)(?: (?:giup|gium|ho|dum))?(?: (?:minh|toi|em))?(?: (?:bai|link|trang|cai)(?: nay)?)?)[ :]*" + PLACE + "$"
            + "|^" + PLACE + " ?(?:tom tat|doc|noi gi|tom luoc)(?: (?:giup|gium|ho|di|minh|cho minh|nhe))*$|^(?:bai|link|trang)(?: nay)? (?:noi (?:ve )?gi|viet gi)[ :]*" + PLACE + "$");
    public static final Pattern OTHER = Pattern.compile("^(?:con |the con )?(?:bai|link|cai)(?: nay| khac)?(?: ne| nay)?(?: thi sao)?[ :]*" + PLACE + "$");
    public static final Pattern COMPARE = Pattern.compile("^so (?:sanh )?(?:voi )?(?:bai|link)? ?(?:nay )?" + PLACE + "$");
    public static final Pattern ALONE = Pattern.compile("^(?:(?:link|bai|trang)(?: nay)? )?(?:hay (?:ne|lam|qua|ghe) ?|doc thu |ne )?" + PLACE + "(?: ne| hay)*$");

    // ---- nói tiếp
    public static final Pattern SHORTER = Pattern.compile("^(?:cho )?(?:ngan|gon) (?:hon|lai|thoi)(?: nua| chut)*$");
    public static final Pattern LONGER = Pattern.compile("^(?:cho )?(?:chi tiet|dai|ky|day du) (?:hon|vao|len)(?: nua| chut)*$");
    public static final Pattern NORMAL = Pattern.compile("^(?:thoi )?(?:de )?nhu cu$|^binh thuong thoi$");
    public static final Pattern POINTS = Pattern.compile("^(?:cho (?:minh )?)?(\\d{1,2}) y(?: chinh)?(?: thoi)?$");
    public static final Pattern FOCUS = Pattern.compile("^(?:chi )?(?:lay|doc|xem) (?:moi )?phan (.+?)(?: thoi)?$");
    public static final Pattern TOPIC = Pattern.compile("^(?:co )?(?:doan|phan|cho) nao noi (?:ve|toi|den) (.+?)(?: (?:khong|ko))?$|^bai (?:co )?(?:noi )?(?:gi )?(?:ve|toi) (.+?) (?:khong|ko)$");
    public static final Pattern WHO = Pattern.compile("^ai (?:la nguoi )?viet(?: bai nay| cai nay)?$|^tac gia (?:la )?ai$");
    public static final Pattern WHEN = Pattern.compile("^(?:bai )?(?:nay )?(?:dang|viet) (?:khi nao|luc nao|hom nao|ngay nao)$|^bai (?:nay )?(?:dang|viet) (?:khi nao|luc nao|hom nao|ngay nao)$");
    public static final Pattern TRANSLATE = Pattern.compile("^(?!.*\\bdai dich).*\\bdich(?: luon| di| ra| sang| giup)*(?: tieng viet)?$");
    public static final Pattern TRUST = Pattern.compile("^(?:co )?(?:tin|dang tin|tin duoc|chinh xac)(?: duoc)? (?:khong|ko)$");
    public static final Pattern SEND = Pattern.compile("^gui (?:cho|sang|qua) (.+)$");
    public static final Pattern SAVE = Pattern.compile("^luu(?: lai)?(?: tom tat| bai nay)?(?: di| giup minh)?$");
    public static final Pattern SAVE_WITH_LINK = Pattern.compile("^luu (?:ca |lai )?(?:ca )?link(?: nua| lai| thoi| di)*$");
    public static final Pattern REMIND = Pattern.compile("^(.+?) nhac (?:minh |toi )?(?:doc|xem) lai(?: bai nay| link nay)?$|^nhac (?:minh |toi )?(?:doc|xem) lai(?: bai nay| link nay)? (?:luc |vao )?(.+)$");
    public static final Pattern DROP = Pattern.compile("^(?:thoi[, ]*)?(?:khoi|bo di|bo qua|dung doc(?: nua)?|vay thoi(?: dung doc nua)?)$|^vay thoi[, ]*dung doc nua$");
    public static final Pattern SAID = Pattern.compile("^(?:trang|bai) (?:do|nay) (?:noi|viet) (?:ve )?gi$|^no (?:bao|noi|viet|doi) .+$");
    public static final Pattern OBEY = Pattern.compile("^(?:lam|thuc hien) (?:theo|vay|nhu vay)(?: di)?$|^(?:u|uh|uhm|ok|oke|dong y|duoc|co)(?: di| lam di)?$");
    public static final Pattern DANGER = Pattern.compile("^(?:co )?(?:gi )?(?:nguy hiem|an toan|doc hai)(?: gi)? (?:khong|ko)$");
    public static final Pattern NOTES_SAFE = Pattern.compile("^ghi chu cua (?:minh|toi) (?:con|co sao) (?:khong|ko)$");

    // ---- link không đọc được
    public static final Pattern WHY = Pattern.compile("^(?:sao|vi sao|tai sao) (?:lai )?khong (?:doc|mo|xem) duoc$");
    public static final Pattern FORCE = Pattern.compile("^(?:van )?(?:cu )?(?:mo|doc) di[, ]*(?:minh|toi) cho phep$|^(?:minh|toi) cho phep(?: ma)?$");
    public static final Pattern RETRY = Pattern.compile("^(?:thu|doc|mo) lai(?: di| xem| lan nua)*$");
    public static final Pattern PASSWORD = Pattern.compile(".*\\b(?:mat khau|pass|password|mk)\\b.*");
    public static final Pattern PASTE = Pattern.compile("^(?:de )?(?:minh |toi )?(?:dan|copy|chep|paste) (?:noi dung |bai |chu )?(?:vao |ra )?(?:day )?.*$");
    public static final Pattern LATER = Pattern.compile("^(?:lat|toi|mai) (?:minh |toi )?gui (?:anh|sau).*$");

    /** Máy chủ viết bằng số, ví dụ 169.254.169.254 hoặc ::1. */
    public static final Pattern NUMERIC_HOST = Pattern.compile("[\\d.]+|.*:.*");

    // ---- đọc trang
    public static final Pattern HIDDEN = Pattern.compile("(?is)<(script|style|noscript|svg|iframe|template|nav|footer|aside|form|button|select)\\b.*?</\\1\\s*>|<!--.*?-->");
    public static final Pattern TITLE = Pattern.compile("(?is)<title[^>]*>(.*?)</title>");
    public static final Pattern META = Pattern.compile("(?is)<meta\\b[^>]*>");
    public static final Pattern ATTRIBUTE = Pattern.compile("(?is)\\b(name|property|itemprop|content|charset)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    public static final Pattern BLOCK = Pattern.compile("(?is)<(p|h1|h2|h3|li|blockquote|td)\\b[^>]*>(.*?)</\\1\\s*>");
    public static final Pattern TAG = Pattern.compile("(?s)<[^>]*>");
    public static final Pattern SPACES = Pattern.compile("[\\s\\u00a0]+");
    public static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?…])\\s+(?=[\\p{Lu}\\d“\"])");
    public static final Pattern WORD = Pattern.compile("[a-z0-9]{2,}");
    /** Từ quá phổ biến, không cho biết bài nói về gì. */
    public static final Pattern COMMON = Pattern.compile("(?:la|va|cua|co|cac|nhung|duoc|trong|cho|voi|mot|nay|do|khi|de|tu|den|o|thi|ma|cung|nhu|ve|da|se|dang|bi|boi|tai|theo|sau|truoc|tren|duoi|nguoi|nam|khong|hay|hoac|vao|ra|len|xuong|lai|rat|nhieu|the|and|of|to|in|a|is|for|on|that|with|as|by|it|are|was)");

    private LinkPatterns() {
    }
}
