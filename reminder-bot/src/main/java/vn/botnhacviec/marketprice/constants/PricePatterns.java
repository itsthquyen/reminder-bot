package vn.botnhacviec.marketprice.constants;

import java.util.regex.Pattern;

/** Mẫu câu hỏi giá, đổi tiền và theo dõi giá, viết trên câu đã bỏ dấu. */
public final class PricePatterns {

    private static final String NOW = "(?: (?:hom nay|bay gio|gio|hien tai|hien nay|the nao))?";
    private static final String HOW_MUCH = "(?:bao nhieu|bao nhiu|the nao|may)(?: tien(?: viet)?| roi| mot (?:luong|chi|cay|lit))*";
    private static final String NUMBER = "(\\d[\\d.,]*(?: ?(?:nghin|ngan|trieu|k|tr))?|mot tram|mot|hai|ba|nam|nua|muoi)";

    // ---- hỏi giá
    public static final Pattern ASK = Pattern.compile("^(?:xem |cho (?:minh |toi )?(?:hoi|xem) )?(?:gia|ty gia) (.+?)" + NOW + "(?: (?:la |gio )?" + HOW_MUCH + ")?$|^(.+?) (?:hom nay |gio |hien tai )?(?:gia )?" + HOW_MUCH + "$");
    public static final Pattern ANY_GOLD = Pattern.compile("(?:.*\\b)?(?:gia )?vang(?: hom nay| the gioi)?$");
    /** “Chứng khoán hôm nay”, “vnindex bao nhiêu”. Có chữ “tin” thì để phần tin tức trả lời. */
    public static final Pattern STOCKS = Pattern.compile("^(?:xem |cho (?:minh |toi )?(?:xem |biet )?)?(?:gia |chi so |thi truong |bang gia )?(?:chung khoan|co phieu|vn ?-?index|vn ?30|hnx(?:-?index)?|upcom)(?: (?:hom nay|hom qua|sang nay|chieu nay|phien nay|bay gio))?(?: (?:the nao|ra sao|sao roi|bao nhieu(?: diem)?|may diem|tang hay giam|len hay xuong|len xuong sao))?$");
    public static final Pattern ALL_RATES = Pattern.compile("^(?!nho|luu|ghi).*\\b(?:ty gia|ti gia|ti gai|hoi doai|ngoai te|tien te)\\b.*$");
    /** Hỏi giữa hai ngoại tệ: “một đô la bằng bao nhiêu euro”. */
    public static final Pattern CROSS = Pattern.compile(".*\\b(?:ty gia|ti gia|hoi doai|bang bao nhieu|la bao nhieu|bao nhieu|tuong duong|chuyen doi|doi|so voi|so sanh|gia tri|tri gia)\\b.*");
    public static final Pattern LEADING_NUMBER = Pattern.compile("(?:^|.*? )" + NUMBER + " (?:dong )?$");
    public static final Pattern OWES_FOREIGN = Pattern.compile("^(.+?) (?:con |dang )?no (?:minh|toi) " + NUMBER + " (.+)$");
    public static final Pattern LABEL = Pattern.compile("^(?:do )?la (tien .+|phi .+)$");
    public static final Pattern NOT_A_PRICE = Pattern.compile("^(?:mua|ban|chi|do xang|nhac|.* no )\\b.*|.*\\b(?:ao vang|meo vang|la vang|deo|gia nhu|giu gia|an sang|het|no minh|no toi|con no|tieu|xai|chi tieu|han muc|ngan sach|vi)\\b.*");
    public static final Pattern MORE = Pattern.compile("^(?:the |va )?(?:con )?(.+?)(?: (?:thi sao|nua|the nao))?$");
    public static final Pattern YESTERDAY = Pattern.compile("^hom qua(?: thi)? (?:bao nhieu|sao|the nao)$");
    public static final Pattern UP_OR_DOWN = Pattern.compile("^(?:dang )?(?:tang hay giam|len hay xuong)(?: vay)?$");
    public static final Pattern LAST_WEEK = Pattern.compile("^so voi tuan truoc(?: thi sao)?$");
    public static final Pattern BUY_OR_SELL = Pattern.compile("^(?:la )?gia (?:mua hay (?:gia )?ban|ban hay (?:gia )?mua)(?: do| vay)?$");
    public static final Pattern SOURCE = Pattern.compile("^(?:lay |gia )?(?:tu |o )?nguon nao(?: vay| the)?$|^lay (?:tu|o) dau(?: vay)?$");
    public static final Pattern UPDATED = Pattern.compile("^cap nhat (?:luc )?(?:may gio|khi nao)$");
    public static final Pattern HIGHEST = Pattern.compile("^tuan nay cao nhat (?:la )?bao nhieu$");
    public static final Pattern QUANTITY = Pattern.compile("^(\\d+|mot|hai|ba|nam|nua) (chi|luong|cay)(?: vang)?(?: la)? (?:bao nhieu|may)(?: tien)?$");
    public static final Pattern ADVICE = Pattern.compile("^co nen (?:mua|ban)\\b.*|^nen (?:mua|ban) (?:khong|chua)$");
    public static final Pattern FORECAST = Pattern.compile("^(?:mai|tuan sau|thang sau|sap toi) (?:co )?(?:tang|giam|len|xuong) (?:khong|tiep khong)$");
    public static final Pattern CHART = Pattern.compile("^ve bieu do\\b.*");

    // ---- đổi tiền
    public static final Pattern CONVERT = Pattern.compile("^(?:doi )?" + NUMBER + " (.+?) (?:bang|la|ra|sang|=)(?: khoang)?(?: (?:bao nhieu|may))?(?: tien| dong)?(?: viet(?: nam)?)?(?: bao nhieu)?$");
    public static final Pattern OTHER_AMOUNT = Pattern.compile("^(?:the |con )?" + NUMBER + " (?:thi sao|thi the nao)$");
    public static final Pattern BACKWARDS = Pattern.compile("^(?:nguoc lai[, ]*)?(\\d.*?) (?:thi )?(?:doi )?(?:duoc|ra|mua duoc) (?:bao nhieu|may)(?: .+)?$");
    public static final Pattern SELL_SIDE = Pattern.compile("^(?:tinh |lay )?(?:theo )?gia ban$");
    public static final Pattern BUY_SIDE = Pattern.compile("^(?:tinh |lay )?(?:theo )?gia mua$");
    public static final Pattern ROUND = Pattern.compile("^lam tron(?: thoi| di)?$");
    public static final Pattern SPEND = Pattern.compile("^ghi (?:chi |vao so )?(?:khoan do|khoan nay|cai do)$|^ghi chi(?: di| luon)?$");
    public static final Pattern SPEND_WALLET = Pattern.compile("^ghi vao (vi .+)$");
    public static final Pattern LENT = Pattern.compile("^(.+?) (?:muon|vay|no) (?:minh|toi) dung .+$");
    public static final Pattern REMEMBER = Pattern.compile("^(?:nho|luu|ghi) (?:lai )?ty gia nay$");

    // ---- theo dõi
    public static final Pattern WATCH_DAILY = Pattern.compile("^(?:them|cho) (?:gia |ty gia )?(.+?) vao ban tin(?: sang)?$|^(?:moi sang|sang nao cung|hang ngay|moi ngay) (?:gui|bao)(?: minh| toi)? (?:gia |ty gia )?(.+)$|^theo doi (?:gia |ty gia )?(.+)$");
    public static final Pattern WATCH_CHANGE = Pattern.compile("^bao (?:minh |toi )?(?:khi|luc) (?:gia )?(.+?) (giam|tang|len|xuong)$");
    public static final Pattern BELOW = Pattern.compile("^(?:a )?(?:gia )?(?:xuong |giam )?(?:duoi|con) (.+?) thi (?:bao|nhac)$");
    public static final Pattern ABOVE = Pattern.compile("^(?:a )?(?:gia )?(?:len |tang )?(?:tren|qua|toi) (.+?) thi (?:bao|nhac)$");
    public static final Pattern OTHER_LEVEL = Pattern.compile("^(?:a |thoi )?(\\d.*?)(?: moi dung| di| thoi)?$");
    public static final Pattern WATCH_MORE = Pattern.compile("^them (.+?)(?: nua)?$");
    public static final Pattern WATCH_LESS = Pattern.compile("^(?:bo|xoa) (.+?)(?: ra| di)?$");
    public static final Pattern BIG_ONLY = Pattern.compile("^chi bao khi (?:chenh|bien dong|thay doi) (?:nhieu|manh|lon)$");
    public static final Pattern WATCH_OFF = Pattern.compile("^(?:tat|thoi|ngung|dung)(?: theo doi)?(?: di| gia)?$");
    public static final Pattern WATCH_LIST = Pattern.compile("^dang theo doi (?:nhung )?(?:gi|gia nao|cai nao)$");
    public static final Pattern ONCE = Pattern.compile("^bao (?:mot|1) lan (?:roi )?thoi$");
    public static final Pattern NO_WEEKEND = Pattern.compile("^(?:cuoi tuan|thu 7 chu nhat) (?:khoi|dung|khong)(?: can)? (?:gui|bao)$");

    private PricePatterns() {
    }

    /** “bao nhiêu đô cho 1 triệu”: hỏi số ngoại tệ, không hỏi số tiền đồng. */
    public static final Pattern AMOUNT_ASKED_FIRST = Pattern.compile(".*\\bbao nhieu (?:dong )?[a-z ]{2,14} (?:cho|de co|tren) .*");
    public static final Pattern HAS_DIGIT = Pattern.compile(".*\\d.*");
    /** Tên hàng có sẵn số: xăng 95, dầu E5, vàng 9999. */
    public static final Pattern NAME_WITH_NUMBER = Pattern.compile(".*(?:95|e5|9999).*");
    public static final Pattern GROUPED_NUMBER = Pattern.compile("\\d{1,3}(?:[.,]\\d{3})+");
}
