package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu EverydayPhraseService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class EverydayPhrasePatterns {

    public static final Pattern PICK = Pattern.compile("^(?:(?:chon|lay|lua chon|phuong an|so|muc|y|cau) )*(?:cai (?:so |thu )?)?(\\d{1,2}|mot|nhat|hai|ba|bon|tu|nam|dau tien|dau|giua|cuoi cung|cuoi)(?: di| nhe| nha| do)*$");
    // ------------------------------------------------------------------ ngày, giờ

    public static final Pattern VIETNAM = Pattern.compile("viet nam|vn|ha noi|sai gon|tp ?hcm|hcm|(?:thanh pho |tp )?ho chi minh|da nang|hue|hai phong|can tho|da lat|nha trang|vung tau|long an|quang ninh|ha long|phu quoc|day|do|minh|cho (?:minh|toi)|thanh pho(?: nay)?");

    // pick
    public static final Pattern PICK_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern KHONG_PHAI_KO_CAI = 
            Pattern.compile("(?:khong phai|khong|ko)(?: phai)?(?: cai)?(?: nao)?(?: ca| het)?|thoi(?: khoi)?|khoi|ke(?: di)?|bo qua|huy|khong can");
    public static final Pattern MINH_TOI_LA_KHOAN = 
            Pattern.compile("(?:(?:minh|toi|la|khoan) )*(?:chi|tien ra|tra|tra cho ho|chi ra|minh tra|dua ho)(?: do| ra| nhe| nha| di| thoi)*");
    public static final Pattern MINH_TOI_LA_KHOAN_2 = 
            Pattern.compile("(?:(?:minh|toi|la|khoan) )*(?:thu|tien vao|nhan|nhan duoc|duoc nhan|ho dua(?: minh)?|thu vao)(?: do| vao| nhe| nha| di| thoi)*");
    public static final Pattern PICK_PATTERN_2 = Pattern.compile("[^a-z0-9/: ]");
    public static final Pattern THU = Pattern.compile("thu [2-7]");
    public static final Pattern NGAY_HOM_QUA_KIA = 
            Pattern.compile("(?:ngay |hom )?(?:hom )?(?:qua|kia|nay|\\d{1,2}(?:/\\d{1,2})?|\\d{1,2}/\\d{1,2}/\\d{4})");

    // early
    public static final Pattern EARLY_PATTERN = Pattern.compile("[.!]+$");
    public static final Pattern UH_OK_OKE_OKIE = 
            Pattern.compile("(?:(?:u|uh|ok|oke|okie|vang|co|yes|dung roi|dong y|chac chan)[, ]+)?(?:xoa|huy|bo)(?: di| luon| luon di| no di| lich do| giup minh| het)+|(?:(?:u|uh|ok|oke|okie|vang|co|yes|dung roi|dong y|chac chan)[, ]+)(?:xoa|huy|bo)(?: di| luon| nhe| nha)*");
    public static final Pattern CHAC_CHAN_ROI_MA = Pattern.compile("chac chan(?: roi| ma)?|dung roi|u|uh|vang");
    public static final Pattern NHAM_THOI_KHONG_KHOAN = 
            Pattern.compile("(?:nham[, ]+)?(?:thoi|khong|khoan|dung)(?:[, ]+(?:xoa|huy|giu lai|giu nguyen|de do|de lai|di|da|nua))+|giu lai(?: di)?|de do(?: di)?|khoan");
    public static final Pattern HOM_DO_NGAY_AY = 
            Pattern.compile(EverydayTextPatterns.F + "\\b(?:hôm đó|ngày đó|hôm ấy|bữa đó|cùng ngày|cùng hôm|hom do|ngay do)\\b");
    public static final Pattern THOI_SUA_DOI_THANH = Pattern.compile("(?:\\d+.* thoi|(?:sua |doi thanh |trong do |bao gom |con lai la ).*)");
    public static final Pattern UH_OK_OKE_OKIE_2 = 
            Pattern.compile("(?:u|uh|ok|oke|okie|oki|vang|da|co|yes|duoc)(?: (?:ban|nhe|nha|dat|nhac|giup|minh|di|luon|cho|ho|voi))*|(?:nho ban|cho|nhac|dat)(?: (?:nhac|dat|giup|minh|di|luon|nhe|nha|voi|lich|dum))*|u|uh|um|ok|oke|okie|oki|co|dong y|duoc|dung|dung roi|dat di|nhac di|(?:u|uh|ok|co) (?:dat|nhac)(?: di)?|xac nhan");
    public static final Pattern KHONG_THOI_KHOI_HUY = Pattern.compile("khong|thoi|khoi|huy|khong can|thoi khoi|bo di|thoi bo di|khong dat");
    public static final Pattern THOI_DOI_SUA_CHUYEN = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:thôi )?(?:(?:đổi|sửa|dời|chuyển)(?: lại)? )?(?:thành |sang |qua |là )?");
    public static final Pattern HOC_DAY_BOT_BAN = Pattern.compile("^(?:hoc|day bot|day ban) ?:.*");
    public static final Pattern DONG_OK_OKE_OKIE = Pattern.compile("dong y|ok|oke|okie|u|uh|xac nhan|dung roi|chot|xac nhan xoa");
    public static final Pattern DONG_OK_OKE_OKIE_2 = 
            Pattern.compile("dong y|ok|oke|okie|(?:u|uh) ?(?:luu di)?|xac nhan|luu|luu di|luu het|luu luon|chot|chot luon");
    public static final Pattern AM = Pattern.compile(".*\\bam\\b.*");

    // teaching
    public static final Pattern TU_GIO_NAY_KHI = 
            Pattern.compile("^(?:tu gio|tu nay|khi)(?: ma)? (?:(?:toi|minh|t|tui) )?noi [\"“']?(.+?)[\"”']? (?:la hieu(?: la)?|nghia la|co nghia la|thi hieu(?: la)?|tuc la|la) (.+)$");
    public static final Pattern TEACHING_PATTERN = Pattern.compile("[\"“”']");

    // clockQuestion
    public static final Pattern VAY_THE_NHI_ROI = Pattern.compile("(?: (?:vay|the|nhi|roi|a|khong|dung khong))+$");
    public static final Pattern NAY_BOT_BAN_OI = 
            Pattern.compile("^(?:(?:nay|bot|ban oi|bot oi|cho (?:minh|toi)(?: biet| hoi)?|lam on|vui long|hay|ban co the|ban co biet|co biet|noi)[, ]+)+");
    public static final Pattern BAY_GIO_HIEN_TAI = 
            Pattern.compile("^(?:(?:bay gio|gio|hien tai|thoi gian|hien gio|gio hien tai|thoi gian hien tai) )*(?:la |dang la )?may gio(?: (?:o|tai|ben) (.+?))?$|^(?:(?:bay gio|gio|hien tai|thoi gian(?: hien tai)?|hien gio) )*(?:o|tai|ben) (.+?) (?:(?:bay gio|dang|la|hien tai) )*may gio$|^(?:gio|thoi gian)(?: hien tai)?(?: (?:o|tai|ben) (.+?))?(?: (?:bay gio|la gi|la bao nhieu))*$");
    public static final Pattern HOM_NAY_BUA_LA = 
            Pattern.compile("(?:(?:hom nay|nay|bua nay)(?: la)? )?(?:ngay |mung |bao nhieu |may )*am lich(?: hom nay)?(?: la)?(?: ngay)?(?: may| bao nhieu| nao)?|(?:hom nay|nay)(?: la)?(?: ngay| mung)? (?:may|bao nhieu) am(?: lich)?|(?:hom nay|nay) am(?: lich)?(?: la)? (?:ngay |mung )?(?:may|bao nhieu)");
    public static final Pattern HOM_NAY_BUA_LA_2 = 
            Pattern.compile("(?:hom nay|nay|bua nay)(?: la)?(?: ngay| thu| thang)+(?: may| bao nhieu| nao| gi)(?: thang may| thu may| roi)*|(?:hom nay )?ngay may thang may|(?:hom nay|nay)(?: la)? thu may ngay may|(?:hom nay |nay )?(?:thu may|ngay may|thang may)");
    public static final Pattern LA_ROI_VAO_THU = 
            Pattern.compile("^(.+?) (?:la |roi vao |vao )*(?:thu may|ngay nao(?: trong tuan)?|ngay thu may|ngay bao nhieu|ngay may)$");
    public static final Pattern CON_BAO_NHIEU_MAY = 
            Pattern.compile("^(?:con )?(?:bao nhieu|may) (?:ngay|hom)(?: nua)?(?: la| thi)*(?: den| toi) (.+)$|^(?:con )?bao lau(?: nua)?(?: la| thi)*(?: den| toi) (.+)$");

    // named
    public static final Pattern TET_AM_NGUYEN_DAN = Pattern.compile("tet(?: am| nguyen dan| am lich)?|mung (?:1|mot) tet");
    public static final Pattern TRUNG_THU_TET = Pattern.compile("trung thu|tet trung thu");
    public static final Pattern RAM_THANG_NAY_TOI = Pattern.compile("ram(?: thang nay| nay| toi)?");
    public static final Pattern NOEL_GIANG_SINH = Pattern.compile("noel|giang sinh");
    public static final Pattern TET_TAY_DUONG_LICH = Pattern.compile("tet (?:tay|duong|duong lich)");
    public static final Pattern QUOC_KHANH = Pattern.compile("quoc khanh");
    public static final Pattern NGAY_THANG_NAM_NAY = 
            Pattern.compile("(?:ngay )?\\d{1,2}(?:(?:/| thang )\\d{1,2}(?:(?:/| nam )\\d{4})?)?(?: thang nay)?");
    public static final Pattern NGAY_THU_HAI_BA = 
            Pattern.compile("(?:ngay )?(?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|(chu nhat))(?: (tuan (?:sau|toi)|tuan nay|toi|nay))?");
    public static final Pattern TUAN_SAU_TOI = Pattern.compile("tuan (?:sau|toi)");
    public static final Pattern NAMED_PATTERN = Pattern.compile("\\d{1,2}");

    // late
    public static final Pattern CONG_TRU_NHAN_CHIA = 
            Pattern.compile("^(\\d{1,9}(?:[.,]\\d+)?) ?(\\+|cong|-|tru|x|\\*|nhan|/|:|chia) ?(\\d{1,9}(?:[.,]\\d+)?)(?: (?:bang|la) (?:may|bao nhieu)| =)?$");
    public static final Pattern CHIA = Pattern.compile("/|:|chia");
    public static final Pattern XONG_ROI_HET_VIEC = Pattern.compile("xong|xong roi|xong het roi|xong viec roi");
    public static final Pattern OK_OKE_OKIE_OKI = 
            Pattern.compile("(?:ok|oke|okie|oki|u|uh|um|xong|xong roi|xong het roi|xong viec roi|duoc roi|da|vang|ro roi)");
    public static final Pattern DONG_XAC_NHAN_HUY = 
            Pattern.compile("(?:dong y|xac nhan|huy|huy di|thoi|thoi huy|khong|khong phai|bo qua|dung roi|dung)");
    public static final Pattern OK_OKE_DA_VANG = Pattern.compile("(?:ok |oke |da |vang )?(?:cam on|thanks?|thank you|tks|cam ta).*");
    public static final Pattern XIN_CHAO_HELLO_HI = Pattern.compile("(?:xin )?chao(?: .*)?|hello.*|hi|alo|chuc (?:buoi sang|ngu ngon|ngay moi).*");
    public static final Pattern TAM_BIET_BYE_HEN = Pattern.compile("(?:tam biet|bye.*|hen gap lai.*|di ngu day.*|ngu ngon.*)");
    public static final Pattern BAN_BOT_MAY_LA = Pattern.compile("(?:ban|bot|may) (?:la ai|ten gi|ten la gi|la gi)|ai tao ra ban.*");
    public static final Pattern BAN_BOT_MAY_LAM = 
            Pattern.compile("(?:ban|bot|may) (?:lam|giup) duoc (?:nhung )?gi.*|(?:ban|bot) co (?:nhung )?(?:tinh nang|chuc nang) gi.*|huong dan(?: su dung)?.*|dung (?:bot|ban) (?:the nao|sao).*");
    public static final Pattern LAM_SAO_MANG_RANG = 
            Pattern.compile(".*\\b(?:lam sao|mang rang|man rang|cach|the nao|lam the nao)\\b.*\\b(?:luu|ghi)(?: lai)? ghi chu\\b.*|(?:lam sao|mang rang|man rang|cach) (?:de )?(?:ghi|luu)\\b.*");
    public static final Pattern KE_NOI_CHUYEN_CAU = 
            Pattern.compile("(?:ke|noi) (?:chuyen|cau) (?:cuoi|vui|hai)(?: di| nghe)*|(?:lam|chon) (?:minh|toi) cuoi.*");
    public static final Pattern HOM_NAY_MINH_TOI = 
            Pattern.compile("(?U)(?:hôm nay |mình |tôi |tui |nay )*(?:buồn|chán|mệt|stress|áp lực|nản|cô đơn|khó chịu|đói|buồn ngủ)(?: (?:quá|ghê|thế|vl|lắm|rồi|muốn chết|thật).*)?|.*\\b(?:mệt|buồn|chán|đói) (?:ghê|quá|thế|vl|mỏi)$");
    public static final Pattern BAT_TAT_MO_DONG = 
            Pattern.compile("(?:bat|tat|mo|dong|chinh|tang|giam) (?:den|dieu hoa|may lanh|tivi|quat|nhac|loa|cua|am luong|bai hat)(?: .*)?|(?!.*\\b(?:\\d{1,2}(?:h|g|:| gio)\\d{0,2}|mai|toi nay|chieu nay|sang nay|trua nay)\\b)(?:goi|nhan tin|gui mail|gui email|dat xe|dat do an) .*");
    public static final Pattern GI_NAO_DAU_MAY = 
            Pattern.compile(".*\\b(?:gi|nao|dau|may|ai|bao nhieu|khong|chua|the nao)$|.*\\b(?:gi|nao|khi nao|o dau|bao nhieu)\\b.*");
    public static final Pattern KHONG_AN_DUOC_KIENG = 
            Pattern.compile("^(.+?) (?:khong an duoc|kieng(?: an)?|di ung)(?: (?:cai )?gi| nhung gi)(?: ay)?$");
    public static final Pattern MINH_TOI_TUI_EM = Pattern.compile("minh|toi|tui|em|t");
    public static final Pattern THICH_AN_UONG_MAU = Pattern.compile("^(.+?) thich (?:an |uong |mau )?(?:gi|mau gi|nhung gi)(?: ay)?$");
    public static final Pattern HOC_LAM_LOP_TRUONG = Pattern.compile("^(.+?) (hoc|lam|o) (?:o )?(lop|truong|cong ty|dau|phong)(?: nao| gi)?$");
    public static final Pattern LATE_PATTERN_2_30_GUI_DE = 
            Pattern.compile("(?U)^(?:.{2,30}) (?:gửi|để|cất|treo|đựng|cho mượn) (?:ở|tại|trong|dưới|trên|bên) .+");
    public static final Pattern MAI_HOM_NAY_NHAC = Pattern.compile(".*\\b(?:mai|hom nay|nhac|\\d+h\\d*)\\b.*");
    public static final Pattern BE_CAO_NANG = Pattern.compile("(?U)^bé \\p{L}+ (?:cao|nặng) .+");

    /** Khen, ừ hử cho qua: không nhờ gì. */
    public static final Pattern SMALL_TALK = Pattern.compile("(?:ok|oke|oki|okie|okela|u|um|vang|da|duoc|on|ngon|tot|gioi|dinh|xin|chuan|tuyet|hay|tien|nhanh|dung|yen tam|biet)(?: (?:roi|lam|qua|vay|ghe|luon|that|do|y minh|la|nha|nhe|a|ban|bot|bn))*(?: (?:cam on|cam on ban|cam on bot))?");

    private EverydayPhrasePatterns() {
    }

    /** Điều đã kể về một người hoặc con vật. {@code subject} đã được Pattern.quote. */
    public static Pattern factAbout(String subject) {
        return Pattern.compile(EverydayPhraseMessages.BI_DI_UNG_THICH_GHET.formatted(subject));
    }
}
