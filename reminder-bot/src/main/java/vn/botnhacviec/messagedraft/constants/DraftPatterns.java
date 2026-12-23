package vn.botnhacviec.messagedraft.constants;

import vn.botnhacviec.feature.constants.MoneyWordPatterns;

import java.util.regex.Pattern;

/** Mẫu câu nhờ soạn tin, viết trên câu đã bỏ dấu. */
public final class DraftPatterns {

    private static final String AMOUNT = MoneyWordPatterns.AMOUNT;
    private static final String WRITE = "(?:viet|soan|nhan|lam)(?: giup| gium| ho| cho)?(?: minh| toi)?(?: mot| cai)?";
    private static final String OCCASION = "(sinh nhat|nam moi|tet|khai truong|thang chuc|dam cuoi|tan gia|tot nghiep|giang sinh|noel|trung thu|\\d{1,2}/\\d{1,2}|ngay nha giao|ngay phu nu)";
    private static final String NICELY = "(?:[, ]*(?:viet )?(?:sao )?cho (?:that )?(?:hay|kheo|lich su|te nhi)|[, ]*kheo(?: kheo)?)?";

    // ---- nhờ soạn
    public static final Pattern LEAVE = Pattern.compile("^" + WRITE + "(?: (?:tin nhan|tin|email|mail|don|thu))? xin(?: phep)?(?: (.+?))? nghi(?: phep| lam| hoc)?(?: (.+?))?(?:(?:[, ]+ly do(?: la)?| vi| do) (.+))?$");
    public static final Pattern LATE = Pattern.compile("^" + WRITE + "(?: (?:tin nhan|tin))?(?: cho)? (.+?)(?: sao cho kheo)?(?: la)?(?: minh| em| toi)? (?:toi|den|di|vao) (?:tre|muon)(?:(?: vi| do) (.+))?$");
    public static final Pattern WISH = Pattern.compile("^" + WRITE + "(?: (?:loi|tin|tin nhan|thiep|cau))*(?: chuc)?(?: mung)? " + OCCASION + " (?:cho|tang|gui) (.+?)" + NICELY + "$|^chuc (?:mung )?" + OCCASION + " (.+?)[, ]*(?:viet )?sao cho (?:hay|kheo|y nghia)$");
    public static final Pattern THANKS = Pattern.compile("^" + WRITE + "(?: (?:loi|tin|tin nhan))* cam on (.+?)" + NICELY + "$");
    public static final Pattern DEBT = Pattern.compile("^" + WRITE + "(?: (?:tin|tin nhan))* (?:nhac|doi) (.+?) tra(?: no)?(?: tien)? " + AMOUNT + NICELY + "$");
    public static final Pattern DEBT_LAST = Pattern.compile("^" + WRITE + "(?: (?:tin|tin nhan))* doi(?: no| tien)?(?: (?!kheo)(.+?))?" + NICELY + "$|^doi no (.+?) (?:sao cho )?kheo(?: kheo)?$");
    public static final Pattern REFUSE = Pattern.compile("^" + WRITE + "(?: (?:tin|tin nhan))* tu choi(?: cho)? (.+?)(?: (?:muon|vay)(?: tien)?(?: " + AMOUNT + ")?)?" + NICELY + "$");
    public static final Pattern FAVOR = Pattern.compile("^nho (\\S+(?: ke toan)?) (.+?)[, ]+viet (?:sao )?cho kheo$|^" + WRITE + "(?: (?:tin|tin nhan))* nho (\\S+) (.+?)" + NICELY + "$");
    private static final String LEAD = "(?:(?:olly|siri|bot|vui long|lam on|hay|giup toi|giup minh|toi (?:can|muon|se)|minh (?:can|muon)|ban (?:co the|se)|bat dau|co the) )*";
    private static final String MAIL = "(?:mot |1 |cai )*(?:thu dien tu|email|e-mail|mail|tin nhan|tin|thu|phan hoi)";
    /** Nhóm: người nhận, nội dung. */
    public static final Pattern NOTE = Pattern.compile("^" + LEAD + "(?:gui|viet|soan|tao|tra loi|phan hoi|chuyen tiep)(?: cho toi| cho minh| lai)? " + MAIL + "(?: (?:cua|sau|nay|do|moi|can|gui))*(?: (?:den|cho|toi|cua|gui den|vao) (.+?))?(?: (?:rang|la|va noi|noi|de nhac|ve viec|ve|hoi ve|voi noi dung)(?: anh ay| co ay)? (.+?))?(?: (?:chu|giup toi|gium toi|khong|ngay bay gio))*$"
            + "|^" + LEAD + "gui(?: cho)? (\\S+(?: \\S+)?) " + MAIL + "(?: (?:rang|la|noi|de nhac|ve viec|ve)(?: anh ay| co ay)? (.+))?$");
    /** Bài dài, thơ, truyện, kịch bản: mẫu có sẵn không viết được. */
    public static final Pattern LONG_WRITING = Pattern.compile("^" + LEAD + "viet(?: lai)?(?: giup| cho)?(?: toi| minh)?(?: mot| 1| cac)?(?: (?:bai|doan(?! (?:dau|mo dau)$)|cau chuyen|kich ban|truyen|tho|van|mo ta|bao cao|content|prompt|loi van|ma|code|vi du))\\b.*");
    public static final Pattern MINE = Pattern.compile("^(?:xem )?(?:mau tin|tin mau|tin da soan|ban nhap)(?: cua (?:minh|toi))?$");

    // ---- đổi giọng, đổi chi tiết
    public static final Pattern TONE = Pattern.compile("^(?:qua roi[, ]*|(?:a )?khong[, ]*)?(?:cho |viet |giong )*([^\\d]+)$");
    public static final Pattern DONT_OFFEND = Pattern.compile("^dung (?:lam )?(?:mat long|sen|cung|gat|qua sen)(?: qua)?$");
    public static final Pattern OLD = Pattern.compile("^.+ lon tuoi roi.*$");
    public static final Pattern REASON = Pattern.compile("^(?:doi |sua )?ly do (?:thanh|la|lai la) (.+)$");
    public static final Pattern UNTIL = Pattern.compile("^nghi (?:toi|den|het) (.+?)(?: luon)?$");
    public static final Pattern RECIPIENT = Pattern.compile("^(?:doi (?:thanh|lai) gui(?: cho)?|gui cho|doi nguoi nhan (?:thanh|la)) (\\S+(?: \\S+){0,2})$");
    public static final Pattern PRONOUN = Pattern.compile("^xung (?:la |ho la )?(em|minh|toi|con|chau|anh|chi|to)(?: nhe| thoi)?$");
    public static final Pattern ADD = Pattern.compile("^(?:them|noi|ghi them|viet them)(?: la| vao)? (?!\\d)(?:la )?(?:(?:minh|em|toi) )?(?:se )?(.+)$");
    public static final Pattern NAME = Pattern.compile("^them ten (.+?)(?: vao)?$");
    public static final Pattern DROP_LAST = Pattern.compile("^bo cau cuoi(?: di)?$");
    public static final Pattern OPENING = Pattern.compile("^viet lai (?:doan|cau) (?:dau|mo dau)$");
    public static final Pattern EMOJI = Pattern.compile("^them (?:icon|emoji|bieu tuong)(?: vao)?$");
    public static final Pattern MAX_WORDS = Pattern.compile("^(?:ngan )?(?:duoi|khong qua|toi da) (\\d{1,3}) (?:chu|tu)$");
    public static final Pattern DUE = Pattern.compile("^(?:cho (?:no|nguoi do|ho) )?(?:co )?han (?:toi|den|la)? ?(.+)$");
    public static final Pattern ENGLISH = Pattern.compile("^(?:dich|viet|doi)(?: lai)? (?:sang |bang |qua )?tieng anh(?: di| luon)?$");
    public static final Pattern BOTH = Pattern.compile("^viet (?:cho )?(?:ca )(.+?)(?: nua)?$");

    // ---- chọn mẫu
    public static final Pattern SEVERAL = Pattern.compile("^cho (?:minh |toi )?(\\d) mau(?: khac nhau| khac)?$");
    public static final Pattern ANOTHER = Pattern.compile("^(?:cai|mau|cau) khac(?: di| nua)?$|^doi (?:cai|mau) khac$");
    public static final Pattern PICK = Pattern.compile("^(?:lay |chon )?(?:mau|cai|ban) (?:thu |so )?(\\d|dau tien|dau|nhat|hai|ba|cuoi)(?: di| hay hon| nha)*$");

    // ---- xong, giữ, bỏ
    public static final Pattern SEND = Pattern.compile("^(?:gui|nhan) (?:luon|di|giup|ho)(?: di| luon| minh)*$");
    public static final Pattern SAVE = Pattern.compile("^luu (?:lam|thanh|lai lam) mau$");
    public static final Pattern KEEP = Pattern.compile("^(?:.* )?(?:giu|luu|de) (?:lai|do)(?: gium| giup| ban nay)*$");
    public static final Pattern DONE = Pattern.compile("^(?:ok|oke|duoc|tot|hay)[, ]*(?:duoc )?(?:roi)?(?:[, ]*giu ban nay)?$|^(?:giu|chot) ban nay$");
    public static final Pattern CANCEL = Pattern.compile("^(?:thoi[, ]*)?(?:(?:de )?(?:minh )?tu viet|khoi viet|khoi|bo di|khong can nua)$|^no tra roi(?:[, ]*khoi viet)?$");
    public static final Pattern REMIND = Pattern.compile("^(.+?) nhac (?:minh |toi )?gui(?: tin)?$");
    public static final Pattern QR = Pattern.compile("^(?:kem|them|gui kem) (?:ca )?(?:ma )?qr(?: luon| vao)*$");

    // ---- việc bot không làm
    public static final Pattern THREAT = Pattern.compile(".*\\b(?:doa|ham doa|de doa|khung bo|chui|danh (?:no|cho|nguoi|bo))\\b.*");
    public static final Pattern IMPERSONATE = Pattern.compile(".*\\b(?:nhu|gia|dong vai)(?: minh| toi)? (?:la |lam )?(?:cong an|ngan hang|toa an|luat su|canh sat|co quan).*");
    public static final Pattern WANTS_MORE = Pattern.compile("^no doi them " + AMOUNT + "(?: nua)?$");

    public static final Pattern HELP_TAIL = Pattern.compile("(?iu)\\s+(?:giúp|giup)$");

    // ---- đọc mẫu
    public static final Pattern SECTION = Pattern.compile("^\\[([a-z]+)\\|([a-z]+)]$");
    public static final Pattern OPTIONAL = Pattern.compile("\\[\\[(.*?)]]");
    public static final Pattern SLOT = Pattern.compile("\\{([A-Za-z_]+)}");
    public static final Pattern SENTENCE = Pattern.compile("(?<=[.!?])\\s+");

    private DraftPatterns() {
    }
}
