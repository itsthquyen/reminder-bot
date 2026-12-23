package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu SettingPhraseTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class SettingPhraseTranslatorPatterns {

    public static final String TIME = "(\\d{1,2}(?:[:hg]\\d{0,2}| ?gio(?: \\d{2}| ruoi)?)?(?: (?:sang|trua|chieu|toi|dem))?)";

    // hhmm
    public static final Pattern GIO_RUOI_SANG_TRUA = Pattern.compile("(\\d{1,2})(?:[:hg]| ?gio ?)?(\\d{2}|ruoi)?(?: (sang|trua|chieu|toi|dem))?");
    public static final Pattern CHIEU_TOI_DEM = Pattern.compile("chieu|toi|dem");

    // settings
    public static final Pattern DUNG_KHONG_KHOI_TAT = 
            Pattern.compile("^(?:dung|khong|khoi|tat)?.*(?:lam phien|yen lang|nhan (?:tin )?cho (?:minh|toi|tui)).* tu " + TIME + " (?:den|toi) " + TIME + ".*$");
    public static final Pattern TAT_BO_HUY_XOA = Pattern.compile("(?:tat|bo|huy|xoa)(?: che do| gio)* yen lang(?: di)?");
    public static final Pattern BAN_DEM_BUOI_TOI = Pattern.compile("(?:ban dem|buoi toi|dem) (?:dung|khong|khoi) (?:nhan|nhac|lam phien|gui).*");
    public static final Pattern TAT_DUNG_NGUNG_BO = 
            Pattern.compile("(?:tat|dung|ngung|bo|huy|khong|dung co|thoi)(?: (?:gui|nhan))?(?: cho (?:minh|toi))? ban tin(?: nua| di| nay)*");
    public static final Pattern BAT_DAT_MO_GUI = 
            Pattern.compile("^(?:bat|dat|mo|gui)(?: cho (?:minh|toi))? ban tin (?:luc |buoi )?(?:sang )?" + TIME + "(?: sang)?(?: va| voi|,) (?:luc |buoi )?(?:toi )?" + TIME + ".*$");
    public static final Pattern TOI_CHIEU_DEM_SANG = Pattern.compile(".*(?:toi|chieu|dem|sang).*");
    public static final Pattern BAT_DAT_MO_GUI_2 = 
            Pattern.compile("^(?:bat|dat|mo|gui)(?: cho (?:minh|toi))? ban tin(?: buoi)?(?: sang)?(?: luc| vao)? " + TIME + "(?: sang)?(?: moi ngay| hang ngay)?$");
    public static final Pattern DOI_CHUYEN_SUA_GIO = 
            Pattern.compile("^(?:doi |chuyen |sua )?(?:gio )?ban tin (?:buoi )?sang (?:sang |thanh |qua |luc )?" + TIME + "$");
    public static final Pattern DOI_CHUYEN_DAT_GIO = 
            Pattern.compile("^(?:doi |chuyen |dat )?(?:gio )?tom tat (?:buoi sang )?(?:sang |thanh |qua |luc |vao )" + TIME + "$");
    public static final Pattern TAT_BO_DUNG_TOM = Pattern.compile("(?:tat|bo|dung) (?:tom tat|ban tom tat)(?: buoi sang| di)*");
    public static final Pattern THOI_TIET_TIN_TUC = 
            Pattern.compile("^(?=.*(?:thoi tiet|tin tuc|tom tat|ban tin|viec trong ngay))(?=.*(?:moi sang|moi ngay|sang nao cung|ngay nao cung|hang ngay|buoi sang)).*?" + TIME + ".*$");
    public static final Pattern NHAC = Pattern.compile(".*\\bnhac\\b.*");
    public static final Pattern GIO_RUOI = Pattern.compile("\\d{1,2}(?:[:hg]\\d{0,2}| gio(?: \\d{2}| ruoi)?)");
    public static final Pattern KHOA_LOCK_BOT_CHAT = Pattern.compile("(?:khoa|lock) (?:bot|chat|tai khoan)(?: cua (?:minh|toi))?(?: lai)?(?: di)?");
    public static final Pattern MINH_TOI_MUON_DAT = 
            Pattern.compile("(?:(?:minh|toi) )?(?:muon )?(?:(?:dat|tao|doi|them|cai)(?: lai)? ma pin|(?:dat|tao|cai) pin)(?: (?:cho|bao mat|moi|bot|tai khoan).*)?");
    public static final Pattern CHO_MINH_TOI_XIN = 
            Pattern.compile("(?:cho (?:minh|toi) )?(?:xin |lay |gui )?(?:link|duong dan) (?:dang nhap|vao web|web)(?: web)?.*|(?:mo|vao|xem) (?:trang )?web(?: .*)?|dang nhap(?: web)?");
    public static final Pattern XUAT_TAI_EXPORT_SAO = 
            Pattern.compile("(?:xuat|tai|export|sao luu)(?: het| toan bo| tat ca)? (?:du lieu|thong tin)(?: .*)?|(?:xoa|huy)(?: het)? tai khoan(?: .*)?");
    public static final Pattern XEM_CAI_DAT_HIEN = Pattern.compile("(?:xem )?cai dat(?: hien tai| cua (?:minh|toi)| the nao| nhu nao| ra sao| dang)*");
    public static final Pattern BOT_BAN_LUU_GIU = 
            Pattern.compile("(?:bot |ban )?(?:luu|giu|cat) (?:du lieu|thong tin)(?: cua (?:minh|toi))? (?:o dau|the nao|bao lau).*|du lieu (?:cua (?:minh|toi) )?(?:co an toan|luu o dau|co bi lo).*");
    public static final Pattern CACH_MUON_LAM_SAO = 
            Pattern.compile("(?:cach |muon |lam sao )?(?:lien ket|ket noi)(?: tai khoan)? (?:voi )?(?:zalo|telegram)(?: .*)?");
    public static final Pattern QUEN_HET_DI_MAY = 
            Pattern.compile("quen (?:het |di )?(?:may |nhung )?(?:cai|thu|gi|chuyen) (?:vua |moi )?(?:noi|nay)(?: di| nay)?|quen (?:het|ngu canh)(?: di)?");
    public static final Pattern BAN_BOT_MAY_DA = 
            Pattern.compile("(?:ban|bot|may) (?:da )?hoc (?:duoc )?(?:nhung )?gi(?: roi)?|(?:xem )?(?:cac )?mau (?:da|cau) (?:hoc|day)");

    private SettingPhraseTranslatorPatterns() {
    }
}
