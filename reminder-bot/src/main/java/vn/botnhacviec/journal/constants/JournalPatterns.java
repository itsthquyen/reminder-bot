package vn.botnhacviec.journal.constants;

import java.util.regex.Pattern;

/** Mẫu câu nhật ký, viết trên câu đã bỏ dấu. */
public final class JournalPatterns {

    public static final Pattern WRITE = Pattern.compile("(?s)^(?:nhat ky|viet nhat ky|ghi nhat ky|ghi vao nhat ky|viet vao nhat ky)(?: hom nay| hom qua)?(?: ?:| )\\s*(\\S.*)$");
    public static final Pattern OF_YESTERDAY = Pattern.compile("(?s)^(?:nhat ky|viet nhat ky|ghi nhat ky) hom qua\\b.*");
    public static final Pattern ON = Pattern.compile("^(?:bat|mo) nhat ky(?: buoi toi)?(?: (?:luc )?(.+))?$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|dung|ngung) (?:nhat ky|hoi nhat ky)$");
    public static final Pattern NOT_WRITING = Pattern.compile("^nhat ky (?:cua|la gi|co|nay|do|hom qua the nao)\\b.*");

    // ---- trả lời câu hỏi tối
    public static final Pattern SKIP = Pattern.compile("^(?:khong co gi|hom nay bo qua|bo qua|thoi|de mai|khong|khong muon ghi)(?: het| ca| dau| hom nay)?$|^(?:met|buon ngu|luoi)[, ]+(?:de )?mai (?:ke|viet|ghi)$");
    public static final Pattern OTHER_PROMPT = Pattern.compile("^(?:hoi )?cau khac(?: di)?$|^doi cau (?:hoi )?(?:khac|di)$");
    public static final Pattern SCORE = Pattern.compile("^(?:hom nay )?(?:cho )?(\\d{1,2})(?: ?/ ?10| diem)$");
    public static final Pattern LATER = Pattern.compile("^hoi (?:tre|muon|som) hon(?: di| chut| ti)*$");
    public static final Pattern ASK_AT = Pattern.compile("^(?:tu mai |tu nay )?hoi (?:minh )?(?:luc|vao) (.+)$");
    /** Câu rõ là việc khác thì không nuốt vào nhật ký. */
    public static final Pattern OTHER_BUSINESS = Pattern.compile("^(?:/|(?:mai|mot|\\d{1,2}h|toi mai|sang mai).*\\bnhac\\b|nhac |dat lich|bao thuc|can mua|tim |xoa |huy |con lich|cho .+ (?:vay|muon) |(?:mat khau|pass|wifi)\\b).*|.*\\b(?:bao nhieu|co mua khong|the nao|may gio|khong ta|la gi|o dau)$|.*\\b(?:nhac minh|nhac toi)\\b.*");

    // ---- chỉnh trang vừa viết
    public static final Pattern APPEND = Pattern.compile("(?s)^(?:them|viet them|ghi them)(?: ?:| la)? (.+)$");
    public static final Pattern APPEND_YESTERDAY = Pattern.compile("(?s)^(?:ghi|viet) (?:them )?hom qua ?: ?(.+)$");
    public static final Pattern EDIT = Pattern.compile("(?s)^(?:sua lai|doi|sua)(?: thanh| la)? ?:? ?(.+)$");
    public static final Pattern UNDO = Pattern.compile("^(?:a )?(?:bo|xoa) (?:cau|doan) (?:vua roi|vua viet|cuoi)$");
    public static final Pattern YESTERDAY_PAGE = Pattern.compile("^(?:do )?la cua hom qua$");
    public static final Pattern DELETE = Pattern.compile("^(?:xoa|bo)(?: trang nay| no| cai nay)?(?: di)?$");
    public static final Pattern READ = Pattern.compile("^doc lai(?: (?:minh|cho minh))?(?: nghe| xem)?$|^xem lai$");
    public static final Pattern LOCK = Pattern.compile("^khoa(?: lai| nhat ky)*(?: bang (?:ma )?pin)?$");
    public static final Pattern PHOTO = Pattern.compile("^them anh (?:vao )?duoc khong$");
    public static final Pattern TO_NOTE = Pattern.compile("^cat vao ghi chu(?: luon)?$");

    // ---- xem lại
    public static final Pattern THIS_MONTH = Pattern.compile("^thang nay (?:minh |toi )?(?:da )?viet (?:nhung )?gi$");
    public static final Pattern WROTE_ON = Pattern.compile("^(hom qua|hom kia|hom nay|ngay .+|thu .+) (?:minh |toi )?(?:da )?viet (?:nhung )?gi$");
    public static final Pattern THEN = Pattern.compile("^(?:con )?(hom kia|hom qua|hom nay)(?: nua| thi sao)?$");
    public static final Pattern LAST_YEAR = Pattern.compile("^ngay nay nam ngoai$");
    public static final Pattern SEARCH = Pattern.compile("^tim (?:hom nao|ngay nao|trang nao) (?:nhac toi|nhac den|noi ve|co) (.+)$");
    public static final Pattern COUNT = Pattern.compile("^(?:minh |da )?viet duoc (?:may|bao nhieu) (?:ngay|trang)(?: roi)?$");
    public static final Pattern MOOD = Pattern.compile("^tuan nay (?:minh )?vui hay buon(?: nhieu)?$");
    public static final Pattern EXPORT = Pattern.compile("^xuat (?:het |nhat ky )?ra file$");
    public static final Pattern PRIVACY = Pattern.compile("^ai doc duoc nhat ky(?: cua (?:minh|toi))?$");
    public static final Pattern WEEKEND = Pattern.compile("^hoi (?:minh )?(?:vao )?cuoi tuan thoi$");
    public static final Pattern CLEAR = Pattern.compile("^xoa (?:het|toan bo|tat ca) nhat ky$");

    private JournalPatterns() {
    }
}
