package vn.botnhacviec.shopping.constants;

import java.util.regex.Pattern;

/** Mẫu câu đi chợ, viết trên câu đã bỏ dấu. */
public final class ShoppingPatterns {

    private static final String LIST = "danh sach(?: chung)?(?: di cho| mua(?: sam| do| hang)?| can mua| do can mua)?";
    private static final String UNIT = "(?:hop|kg|ky|ki|can|goi|chai|vi|qua|trai|bich|tui|lit|gam|g|lon|cai|bo|mo|cu|thung|loc|cuon|tuyp|lang)";
    private static final String QUANTITY = "((?:\\d+(?:[.,]\\d+)?|nua|mot|hai|ba|bon|nam|sau|muoi|vai) ?" + UNIT + ")";

    /** Có lời nhắc hoặc số tiền thì không phải là thêm món. */
    public static final Pattern NOT_SHOPPING = Pattern.compile(".*\\b(?:nhac|dat lich|bao thuc|ghi chu|ngan sach|bao nhieu|bn tien|cuoc hen|lien lac|co so du lieu)\\b.*");

    public static final Pattern NEED_TO_BUY = Pattern.compile("^(?:minh |mk |toi |nha |nha minh )?(?:(?:di cho|di sieu thi),? (?:nho |can |phai )?mua|(?:can|phai|nho|can phai) mua)(?: them)? (.+)$");
    public static final Pattern WRITE_TO_LIST = Pattern.compile("^(?:ghi|them|cho|bo sung)(?: them)? vao " + LIST + ":? (.+)$");
    public static final Pattern ADD_TO_LIST = Pattern.compile("^(?:ghi|them|cho|bo sung)(?: them)? (.+?) vao " + LIST + "$");
    public static final Pattern LIST_IS = Pattern.compile("^danh sach (?:di cho|mua sam|mua do|can mua)(?: co|:| gom|:? la) ?(.+)$");
    public static final Pattern RAN_OUT = Pattern.compile("^(?:nha )?het (.+?) roi(?:, (?:ca |va )?(.+?)(?: nua)?)?,? (?:ghi|them|cho) vao " + LIST + "$");
    public static final Pattern SHOW_LIST = Pattern.compile("^(?:cho (?:minh |toi )?)?(?:xem|mo|doc|hien)(?: lai)? danh sach(?: di cho| mua(?: sam| do)?| can mua)$|^danh sach (?:di cho|mua sam|can mua)$");

    /** Đọc trên câu còn dấu, vì “cả cà chua” và “cá hồi” bỏ dấu thì lẫn nhau. */
    public static final Pattern MORE_ITEMS = Pattern.compile("(?iuU)^(?:thêm|them|cả|và cả|với cả|ca(?=[ a-z]*$))(?: cả| thêm)? (.+?)(?: nữa| nua| luôn| luon)*$");
    public static final Pattern BARE_ITEMS = Pattern.compile("(?iuU)^(?!với |voi |tôi |mình )(.+?)(?: (?:nữa|nua|luôn|luon))+$");
    public static final Pattern ITEM_WITH_QUANTITY = Pattern.compile("^(?:them )?(.+?)(?: lay| mua)? " + QUANTITY + "(?: thoi)?$");
    public static final Pattern LAST_QUANTITY = Pattern.compile("^(?:lay|mua)(?: tam| khoang)? " + QUANTITY + "$");
    public static final Pattern WRONG_ITEM = Pattern.compile("^nham(?: roi)?[, ]+(?:la )?(.+)$");
    public static final Pattern REPLACE = Pattern.compile("^(.+?) (?:doi|thay)(?: thanh| bang| qua| sang) (.+)$|^(?:doi|thay) (.+?) (?:thanh|bang|qua|sang) (.+)$");
    public static final Pattern REMOVE = Pattern.compile("^(?:thoi )?(?:khoi|bo|xoa|khong can|dung mua|gach)(?: mua)? (.+?)(?: ra| di| khoi danh sach)*(?:, .*)?$");
    public static final Pattern REMOVE_POINTED = Pattern.compile("^(?:cai|mon) .+ (?:bo|xoa|khoi)(?: di| ra)?$");
    public static final Pattern NOTE = Pattern.compile("^(.+?) (?:chon |lay )?(loai .+)$");
    public static final Pattern OUT_OF_STOCK = Pattern.compile("^(?:het hang|khong co|khong con) (.+)$");
    public static final Pattern TOO_EXPENSIVE = Pattern.compile("^(.+?) (?:mac|dat)(?: qua| the)?,? (?:thoi )?de (?:lan sau|bua khac|sau)$");

    public static final Pattern ALL_BOUGHT = Pattern.compile("^(?:da |vua )?(?:mua|lay|xong|co)(?: duoc)? (?:het|du|day du|tat ca)(?: ca| do)?(?: roi)?$|^xong het(?: roi)?$");
    public static final Pattern BOUGHT = Pattern.compile("^(?:da |vua |moi )?(?:mua|co|xong|lay|kiem)(?: duoc)? (.+?)(?: roi| xong)*$");
    public static final Pattern POINTED_DONE = Pattern.compile("^(hai |ba )?(?:cai|mon) .*?(?:dau|cuoi|nhat|hai|ba|tu|nam|\\d)(?: tien| cung)? (?:xong|mua|co)(?: roi)?$");
    public static final Pattern NOT_YET = Pattern.compile("^(?:chua|nham)(?: mua)?(?: dau)?,? ?(?:bo (?:tich|gach|danh dau)(?: di)?)?$|^bo (?:tich|gach)(?: di| ra)?$");

    public static final Pattern WHAT_LEFT = Pattern.compile("^(?:con|thieu)(?: quen| thieu)?(?: (?:gi|j|mon gi|nhung gi|may mon|bao nhieu mon))(?: nua)?(?: khong| ko| k)?(?: ta)?$|^(?:cho )?xem danh sach$|^cho xem$");
    public static final Pattern CLEAR = Pattern.compile("^(?:xoa|don|bo)(?: (?:het|sach|ca|toan bo))+(?: danh sach)?(?: di)?$|^xoa danh sach(?: di| nay)?$");
    public static final Pattern CLEAR_DONE = Pattern.compile("^(?:don|xoa|bo)(?: may| nhung| cac)? mon da mua(?: di)?$");
    public static final Pattern SAVE_TEMPLATE = Pattern.compile("^luu(?: lai)?(?: thanh| lam) danh sach (?:hang tuan|mau|co dinh)$");
    public static final Pattern USE_TEMPLATE = Pattern.compile("^(?:mua )?(?:giong|nhu) (?:tuan truoc|lan truoc|hom truoc|moi khi|moi lan)(?: di)?$");
    /** Câu ra lệnh chung về danh sách, không nói tên món. */
    public static final Pattern ANY_LIST_QUERY = Pattern.compile(".*\\b(?:co|nhung|cac|liet ke|may|bao nhieu|cho (?:toi|minh) (?:xem|biet)|hien thi|doc|xem|kiem tra|tim|con lai|cho biet|noi)\\b.*\\bdanh sach\\b.*|.*\\bdanh sach\\b.*\\b(?:co gi|gi|nao|khong|the nao|bao nhieu|la gi)$|^danh sach (?:tap hoa|cua (?:toi|minh)|mua sam cua (?:toi|minh)|hien tai|viec can lam)$");
    public static final Pattern ANY_LIST_NEW = Pattern.compile("^(?:\\S+ )?(?:vui long |lam on |hay |toi (?:muon|can) |minh (?:muon|can) )*(?:tao|lap|bat dau|chuan bi|mo|len)(?: cho (?:toi|minh))?(?: mot| 1)? danh sach(?: moi| viec can lam| mua sam| tap hoa| khac)*(?: moi)?(?: cho (?:toi|minh))?$");
    public static final Pattern ANY_LIST_ADD = Pattern.compile("^(?:\\S+ )?(?:vui long |lam on |hay |toi (?:muon|can) |minh (?:muon|can) |ban (?:co the )?)*(?:them|bo sung|dat|cho|dua)(?: muc| mat hang)? (.+?) (?:vao|len|trong)(?: trong)? danh sach(?: tap hoa| mua sam| mua hang| do an| thuc pham| can mua| di cho)*(?: cua (?:toi|minh))?$");
    public static final Pattern ANY_LIST_REMOVE = Pattern.compile("^(?:\\S+ )?(?:vui long |lam on |hay |toi (?:muon|can) |minh (?:muon|can) )*(?:xoa|bo|loai bo|go|lay)(?: muc| mat hang| mua)? (.+?) (?:khoi|ra khoi|trong|o|tu)(?: trong)? danh sach(?: tap hoa| mua sam| mua hang| can mua| di cho)*(?: cua (?:toi|minh))?$");
    public static final Pattern ANY_LIST_CLEAR = Pattern.compile("^(?:\\S+ )?(?:vui long |lam on |hay )*(?:xoa|huy|bo|don)(?: het| toan bo| tat ca| moi thu)*(?: trong| cac muc trong| muc trong)? danh sach(?: nay| do| tap hoa| mua sam| mua hang| di cho)*(?: cua (?:toi|minh))?(?: di)?$");
    public static final Pattern NEW_LIST = Pattern.compile("^(?:tao|lap|mo) danh sach(?: rieng| moi| khac)*(?: mua)?(?: cho)? (.+)$");
    public static final Pattern SEND_TO = Pattern.compile("^(?:gui|chuyen)(?: danh sach)?(?: nay)? cho (.+)$");
    public static final Pattern BUY_AT = Pattern.compile("^mua (?:o|tai) (.+)$");
    public static final Pattern YESTERDAY = Pattern.compile("^(?:hom qua|lan truoc|tuan truoc|hom truoc)(?: minh| mk| toi)? (?:da )?mua (?:gi|j|nhung gi)(?: vay| the)?$");
    public static final Pattern NO_RECORD = Pattern.compile("^(?:khoi|khong can|khong|dung|thoi)(?: can)?(?: ghi)?(?: tien| lai)?$");

    /** Tên món rồi tới giá, đọc trên câu còn dấu. */
    public static final Pattern ITEM_PRICE = Pattern.compile("(?iuU)^(\\p{L}[\\p{L} ]*?)(?: hết| het| giá| gia)? (\\d[\\d.,]* ?\\p{L}*\\d*)$");

    private ShoppingPatterns() {
    }
}
