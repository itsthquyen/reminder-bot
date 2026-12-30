package vn.botnhacviec.ainews.constants;

import java.util.regex.Pattern;

/** Câu lệnh của phần tin AI. Câu đã bỏ dấu, viết thường. Phải có chữ “tin AI” rõ ràng vì “ai” còn là đại từ hỏi. */
public final class AiNewsPatterns {

    private static final String NEWS = "tin (?:tuc )?(?:ve )?ai";

    public static final Pattern ON = Pattern.compile("^(?:bat|theo doi|dang ky|nhan|bao)(?: (?:toi|minh|cho toi|cho minh))? (?:thong bao |ban )?" + NEWS + "(?: 24/24| lien tuc| moi)?$"
            + "|^(?:co|khi co|he co) " + NEWS + "(?: (?:nao )?moi)?,? (?:thi |la )?(?:bao|nhac|thong bao|nhan)(?: ngay)?(?: (?:cho )?(?:toi|minh))?(?: ngay| lien| luon)?$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|bo|dung|ngung|huy)(?: theo doi| bao| gui| nhan| thong bao)? " + NEWS + "$");
    public static final Pattern BIG = Pattern.compile("^" + NEWS + " (?:chi|chi bao|chi can) (?:bao )?tin lon$");
    public static final Pattern EVERYTHING = Pattern.compile("^" + NEWS + " (?:bao |gui )?(?:tat ca|het|moi tin)$");
    public static final Pattern NIGHT_ON = Pattern.compile("^" + NEWS + " (?:ban dem|dem|khuya|gio yen lang) (?:van|cu|cung) bao$|^" + NEWS + " bao ca (?:ban )?dem$");
    public static final Pattern NIGHT_OFF = Pattern.compile("^" + NEWS + " (?:ban dem|dem|khuya|gio yen lang) (?:dung|khong|thoi)(?: co)? bao$|^" + NEWS + " (?:dung|khong) bao (?:ban )?dem$");
    public static final Pattern INCIDENTS_ON = Pattern.compile("^" + NEWS + " (?:bao )?(?:ca |them )?su co$");
    public static final Pattern INCIDENTS_OFF = Pattern.compile("^" + NEWS + " (?:bo|dung bao|khong bao|thoi bao|tat) su co$");
    public static final Pattern FOLLOW = Pattern.compile("^" + NEWS + " theo doi (?:them )?(?:tu khoa )?(.+)$");
    /** Câu ngắn hơn, chỉ hiểu khi người này đang bật tin AI. */
    public static final Pattern FOLLOW_SHORT = Pattern.compile("^theo doi them (?:tu khoa )?(.+)$");
    public static final Pattern UNFOLLOW = Pattern.compile("^(?:" + NEWS + " )?(?:bo|thoi|ngung) theo doi (?:tu khoa )?(.+)$");
    public static final Pattern UNMUTE = Pattern.compile("^" + NEWS + " bao lai (?:du loai|tat ca|du cac loai)$");
    public static final Pattern STATUS = Pattern.compile("^" + NEWS + " (?:dang )?(?:the nao|cai dat|trang thai|theo doi gi|nguon nao|lay o dau)$|^cai dat " + NEWS + "$");
    public static final Pattern SHOW = Pattern.compile("^(?:xem |doc |co |cho (?:toi |minh )?(?:xem )?)?" + NEWS + "(?: (?:hom nay|moi|moi nhat|24h|24 gio qua|co gi|co gi moi|co gi hot))*(?: khong)?$"
            + "|^(?:hom nay )" + NEWS + " co gi(?: moi| hot)?$");
    public static final Pattern WHY = Pattern.compile("^(?:sao|vi sao|tai sao) tin (?:ai )?(?:nay|do|vua roi|vua nay) (?:lai )?(?:duoc )?bao(?: ngay)?$");

    private AiNewsPatterns() {
    }
}
