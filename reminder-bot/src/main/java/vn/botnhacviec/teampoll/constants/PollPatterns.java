package vn.botnhacviec.teampoll.constants;

import java.util.regex.Pattern;

/** Mẫu câu bình chọn, viết trên câu đã bỏ dấu. Phiếu bằng chữ phải khớp cả câu vì cả nhóm đang trò chuyện. */
public final class PollPatterns {

    private static final String END = "(?: (?:nha|nhe|nhen|luon|di|a|ne|nua))*";
    /** Có đúng là giờ không thì WhenReader xét tiếp. */
    private static final String TIME = "(.{2,24}?)";

    // ---- tạo
    public static final Pattern START = Pattern.compile("^(?:(?:tao |mo |lam )?(?:binh chon|bo phieu|vote|poll)|moi nguoi (?:oi )?(?:chon|vote)(?: di)?|chon mon)\\b(.*)$");
    public static final Pattern LEAD = Pattern.compile("^(?:[:, ]+|(?:xem|di|giua|giup|chon)\\b ?)+");
    public static final Pattern NUMBERED = Pattern.compile("^\\d{1,2}[.):]? +");
    public static final Pattern OR = Pattern.compile(" (?:hay la|hay|hoac) |\\s*[,;/]\\s*|\\s*\\n\\s*");

    // ---- phiếu
    public static final Pattern NUMBER_VOTE = Pattern.compile("^(?:(?:minh |em |anh |chi |toi |to )?(?:chon |vote |bau )?(?:so |cai so |cai )?|(?:a )?(?:doi (?:sang|thanh|qua) )(?:so )?)(\\d{1,2})" + END + "$");
    public static final Pattern TWO_NUMBERS = Pattern.compile("^(?:chon )?(\\d{1,2})(?: ?(?:va|voi|,|\\+) ?)(\\d{1,2})" + END + "$");
    public static final Pattern WORD_VOTE = Pattern.compile("^(?:(?:minh |em |anh |chi |toi |to )?(?:chon |vote |bau |theo )?|(?:a )?doi (?:sang|thanh|qua) )(.+?)" + END + "$");
    public static final Pattern ORDINAL_VOTE = Pattern.compile("^(?:chon )?(?:cai|mon|thu) (dau tien|dau|nhat|hai|ba|tu|cuoi cung|cuoi)" + END + "$");
    public static final Pattern SAME_AS = Pattern.compile("^(?:minh |em )?(?:nhu|giong|theo) (.+?)" + END + "$");
    public static final Pattern ABSTAIN = Pattern.compile("^(?:minh |em )?(?:bo )?phieu trang" + END + "$");

    // ---- chỉnh
    public static final Pattern ADD = Pattern.compile("^them (?:lua chon |mon |cho )?(.+?)(?: nua| di| vao| voi)*$");
    public static final Pattern MULTIPLE = Pattern.compile("^(?:cho )?chon (?:duoc )?nhieu (?:cai|mon|lua chon)(?: duoc)?$");
    public static final Pattern ANONYMOUS = Pattern.compile("^(?:an ten(?: nguoi (?:chon|bau|vote))?|binh chon an danh|an danh(?: di)?)$");
    public static final Pattern CLOSE_AT = Pattern.compile("^(?:(?:den |toi )?" + TIME + " (?:thi )?(?:chot|dong)(?: di| nha| nhe)?|(?:chot|dong) luc " + TIME + ")$");
    public static final Pattern REMOVE = Pattern.compile("^(?:bo|xoa) (.+?)(?: ra| di)$");
    public static final Pattern CANCEL = Pattern.compile("^(?:huy|xoa|bo) (?:binh chon|vote|poll)(?: nay| di)?$");
    public static final Pattern CHANGE_QUESTION = Pattern.compile("^doi cau hoi(?: .*)?$");
    public static final Pattern REMIND = Pattern.compile("^nhac (?:may |nhung )?(?:ai|nguoi|dua) chua (?:chon|vote|bau)$");
    public static final Pattern RESTART = Pattern.compile("^(?:lam|chon|vote|binh chon) lai tu dau$");
    public static final Pattern REOPEN = Pattern.compile("^mo lai (?:binh chon|vote|poll)$");

    // ---- kết quả
    public static final Pattern CLOSE = Pattern.compile("^(?:chot|dong)(?: (?:di|binh chon|lai|vote|luon|so))*$");
    public static final Pattern LEADING = Pattern.compile("^(?:cai|mon|cho|ben) nao (?:dang )?(?:thang|dan|nhieu (?:phieu )?nhat)$|^ket qua(?: binh chon)?(?: sao(?: roi)?| the nao)?$");
    public static final Pattern WHO = Pattern.compile("^(?:nhung )?ai (?:da )?(?:chon|vote|bau) (.+)$");
    public static final Pattern MISSING = Pattern.compile("^(?:con )?ai chua (?:chon|vote|bau)$");
    public static final Pattern TIE = Pattern.compile("^(?:ua |o )?(?:hoa|bang phieu)(?: ma| roi| nhau)*$");
    public static final Pattern TIE_HELP = Pattern.compile("^(?:neu )?(?:hoa|bang phieu) thi (?:sao|lam sao|tinh sao)$");
    public static final Pattern HISTORY = Pattern.compile("^lan truoc (?:chot|chon|di|an) (?:mon |cho )?(?:gi|dau|nao)$");
    public static final Pattern SET_TIME = Pattern.compile("^(?:dat|len) lich (.+?)(?: luon| di| cho ca nhom)*$|^nhac ca nhom (?:luc )?(.+)$");
    public static final Pattern SPLIT = Pattern.compile("^(?:het|tong) (.+?)[, ]+chia (?:deu|ra|di)(?: (\\d{1,2}) nguoi)?$");

    private PollPatterns() {
    }
}
