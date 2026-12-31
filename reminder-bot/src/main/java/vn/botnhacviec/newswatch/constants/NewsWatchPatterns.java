package vn.botnhacviec.newswatch.constants;

import java.util.regex.Pattern;

/** Câu lệnh của phần tin nóng. Câu đã bỏ dấu, viết thường. Phải có chữ “tin AI” rõ ràng vì “ai” còn là đại từ hỏi. */
public final class NewsWatchPatterns {

    private static final String ONE = "(?:chinh tri|ai)";
    /** “chính trị và AI”, “chính trị, AI”. */
    private static final String NAMED = ONE + "(?:(?: va|,| voi| cung|, va| \\+) " + ONE + ")?";
    private static final String HOT = "(?:hot|nong hoi|nong)";
    /** Không nêu tên chủ đề, như “tin hot”, là mọi chủ đề. */
    private static final String NEWS = "(?:cac |nhung |moi )?tin (?:tuc )?(?:" + HOT + "(?: (?:ve )?" + NAMED + ")?|(?:ve )?" + NAMED + "(?: " + HOT + ")?)";
    private static final String ME = "(?: (?:cho )?(?:toi|minh|em|anh|chi))?";
    private static final String TAIL = "(?: (?:24/24|lien tuc|moi|moi nhat|day du|tu dong|ngay|ngay lap tuc|lien|luon|hang ngay|moi ngay|trong ngay|(?:cho )?(?:toi|minh)|duoc khong|nhe|nha|di|voi))*";
    private static final String DAILY = "(?:moi ngay|hang ngay|hom nao|ngay nao|(?:moi |hang )?(?:buoi )?sang(?: nao)?)(?: cung)?";
    private static final String PLEASE = "^(?:(?:hay|giup (?:toi|minh)|nho bot|bot) )?";

    /** Câu nào không có các chữ này thì chắc chắn không phải nói với phần tin nóng. */
    public static final Pattern ABOUT_NEWS = Pattern.compile("\\b(?:tin|theo doi|thong bao|(?:moi|hot) ve)\\b");
    public static final Pattern POLITICS = Pattern.compile("\\bchinh tri\\b");
    public static final Pattern AI = Pattern.compile("\\bai\\b");

    public static final Pattern ON = Pattern.compile(PLEASE + "(?:bat|theo doi|dang ky|nhan|bao|thong bao)(?: tu dong| lien tuc)?" + ME + "(?: thong bao| ban)? " + NEWS + TAIL + "$"
            + "|" + PLEASE + "(?:(?:lam|gui|cap nhat|bao|nhan|thong bao) )?tu dong(?: (?:lam|gui|cap nhat|bao|nhan|thong bao))?" + ME + " " + NEWS + TAIL + "$"
            + "|" + PLEASE + "(?:(?:toi|minh|em|anh|chi) )?(?:muon|can) (?:duoc )?(?:nhan|theo doi|cap nhat)(?: thong bao| ban)? " + NEWS + TAIL + "$"
            + "|" + PLEASE + "(?:gui|cap nhat)" + ME + " " + NEWS + "(?: cho (?:toi|minh))? (?:tu dong|lien tuc|24/24|hang ngay|moi ngay)" + TAIL + "$"
            + "|^" + DAILY + " (?:gui|bao|cap nhat)" + ME + " " + NEWS + TAIL + "$"
            + "|^(?:bat|nhan) thong bao (?:ve )?" + NAMED + TAIL + "$"
            + "|^(?:co|khi co|he co) " + NEWS + "(?: (?:nao )?moi)?,? (?:thi |la )?(?:tu dong )?(?:bao|nhac|thong bao|nhan|gui)" + TAIL + "$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|bo|dung|ngung|huy|thoi)(?: theo doi| bao| gui| nhan| thong bao)? " + NEWS + "(?: nua| di)*$");
    public static final Pattern BIG = Pattern.compile("^" + NEWS + " (?:chi|chi bao|chi can) (?:bao )?tin lon$");
    public static final Pattern EVERYTHING = Pattern.compile("^" + NEWS + " (?:bao |gui )?(?:tat ca|het|moi tin)$");
    public static final Pattern NIGHT_ON = Pattern.compile("^" + NEWS + " (?:ban dem|dem|khuya|gio yen lang) (?:van|cu|cung) bao$|^" + NEWS + " bao ca (?:ban )?dem$");
    public static final Pattern NIGHT_OFF = Pattern.compile("^" + NEWS + " (?:ban dem|dem|khuya|gio yen lang) (?:dung|khong|thoi)(?: co)? bao$|^" + NEWS + " (?:dung|khong) bao (?:ban )?dem$");
    public static final Pattern INCIDENTS_ON = Pattern.compile("^tin (?:tuc )?(?:ve )?ai (?:bao )?(?:ca |them )?su co$");
    public static final Pattern INCIDENTS_OFF = Pattern.compile("^tin (?:tuc )?(?:ve )?ai (?:bo|dung bao|khong bao|thoi bao|tat) su co$");
    public static final Pattern FOLLOW = Pattern.compile("^(" + NEWS + ") theo doi (?:them )?(?:tu khoa )?(.+)$");
    /** Câu ngắn hơn, chỉ hiểu khi người này đang bật tin nóng. */
    public static final Pattern FOLLOW_SHORT = Pattern.compile("^theo doi them (?:tu khoa )?(.+)$");
    public static final Pattern UNFOLLOW = Pattern.compile("^(?:(" + NEWS + ") )?(?:bo|thoi|ngung) theo doi (?:tu khoa )?(.+)$");
    public static final Pattern UNMUTE = Pattern.compile("^" + NEWS + " bao lai (?:du loai|tat ca|du cac loai)$");
    public static final Pattern STATUS = Pattern.compile("^" + NEWS + " (?:dang )?(?:the nao|cai dat|trang thai|theo doi gi|nguon nao|lay o dau)$|^cai dat " + NEWS + "$");
    public static final Pattern SHOW = Pattern.compile("^(?:xem |doc |co |(?:gui |cap nhat )?cho (?:toi |minh )?(?:xem )?|gui |cap nhat )?" + NEWS + "(?: (?:hom nay|moi|moi nhat|24h|24 gio qua|co gi|co gi moi|co gi hot|cho (?:toi|minh)))*(?: khong)?$"
            + "|^(?:hom nay )?co (?:tin )?gi (?:moi |hot )?ve " + NAMED + "(?: hom nay)?(?: khong)?$"
            + "|^(?:hom nay )" + NEWS + " co gi(?: moi| hot)?$");
    public static final Pattern MORE = Pattern.compile("^(?:xem |doc |cho (?:toi |minh )?(?:xem )?)?(?:them|tiep) " + NEWS + "(?: nua| khac| di)*$|^con " + NEWS + " (?:nao |gi )?(?:nua|khac)(?: khong)?$");
    public static final Pattern WHY = Pattern.compile("^(?:sao|vi sao|tai sao) tin (?:(?:ai|chinh tri|hot|nong) )?(?:nay|do|vua roi|vua nay) (?:lai )?(?:duoc )?bao(?: ngay)?$");

    /** Hỏi vì sao chưa nhận được gì, thường là vì chưa bật. */
    public static final Pattern MISSING = Pattern.compile("^(?:sao|vi sao|tai sao|the nao ma)(?: (?:hom nay|ca ngay|sang nay|toi nay|may nay|mai|lau roi|bot|toi|minh|ma))* (?:khong|chua)"
            + "(?: (?:thay|co|nhan duoc|nhan|duoc|bao|gui|nhac))+(?: (?:thong bao|gi|ban|cho (?:toi|minh)))*(?: ve)? (?:" + NEWS + "|" + NAMED + ")(?: (?:nao|gi|het|ca|vay|the|cho (?:toi|minh)|hom nay))*$");

    /** Dữ liệu của nút: việc, mã chuyện, mã bài. */
    public static final Pattern PRESSED = Pattern.compile("(" + NewsWatchConstants.LESS + "|" + NewsWatchConstants.SAVE + "):(\\d{1,18}):(\\d{1,18})");

    private NewsWatchPatterns() {
    }
}
