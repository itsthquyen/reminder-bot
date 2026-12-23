package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu ChatLanguage dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ChatLanguagePatterns {

    public static final Pattern PASSWORD = Pattern.compile("\\b(?:mat\\s*khau|mk|pass(?:word)?|pwd)\\b");
    public static final Pattern CASUAL_NO=Pattern.compile("(?iuU)\\b(?:hok|hông|hong|hổng|khum|hem|hôngg|khong|không|ko|k0|khg|chưa|chua|chẳng)\\b");
    public static final Pattern PRIVATE=Pattern.compile("\\b(?:ma pin|pin|ma otp|otp|stk|so tai khoan|cccd|can cuoc|ma xac nhan|ma xac thuc)\\b|(?<!\\d)(?:\\d[ .-]?){9,19}(?!\\d)");
    // Tên hàng có chữ trông như phủ định ("chân không") hoặc bỏ dấu thì trùng lệnh ("sữa" → "sua").
    public static final Pattern PRODUCT=Pattern.compile(
            "(?iuU)\\b(?:cái cân|máy khoan|cà chua|nhỏ mắt|chân không|hut chan khong|không (?:dây|đường|cồn|độ|khí)|sữa|lựu|tím|nhạc|váy)\\b");

    // terms
    public static final Pattern MST_MA_SO_THUE = Pattern.compile("\\b(?:mst|ma so thue)\\b");
    public static final Pattern MSSV_MA_SINH_VIEN = Pattern.compile("\\b(?:mssv|ma sinh vien)\\b");
    public static final Pattern NTN_NHU_NAO = Pattern.compile("\\b(?:ntn|nhu nao)\\b");
    public static final Pattern KO_KH_KHONG_HOK = Pattern.compile("\\b(?:ko|kh|khong|hok|hong|khum|hem|khg|k0|k)\\b");
    public static final Pattern BN_BNH_BNHIU_BAO = Pattern.compile("\\b(?:bn|bnh|bnhiu|bao nhiu)\\b");
    public static final Pattern CAN_CUOC_CONG_DAN = Pattern.compile("\\b(?:can cuoc cong dan|can cuoc|cccd)\\b");
    public static final Pattern EMAIL_MAIL = Pattern.compile("\\b(?:email|e-mail|mail)\\b");
    public static final Pattern BIEN_SO_XE_BSX = Pattern.compile("\\b(?:bien so xe|bien so|bsx)\\b");
    public static final Pattern SINH_NHAT_SNHAT_SN = Pattern.compile("\\b(?:sinh nhat|snhat|sn)\\b");
    public static final Pattern DIA_CHI_DCHI_DC = Pattern.compile("\\b(?:dia chi|dchi|d/c)\\b|^dc\\b");
    public static final Pattern TAI_KHOAN_TK = Pattern.compile("\\b(?:tai khoan|tk)\\b");
    public static final Pattern SO_TAI_KHOAN_TK = Pattern.compile("\\b(?:so tai khoan|so tk|stk)\\b");
    public static final Pattern SO_DIEN_THOAI_SDT = Pattern.compile("\\b(?:so dien thoai|sdt|sddt|so dt|dien thoai|dt)\\b");
    public static final Pattern WI_FI_WF = Pattern.compile("\\b(?:wi[ -]?fi|wf)\\b");

    // reminder
    public static final Pattern LAM_NOP_BT = Pattern.compile("(?iu)(\\b(?:làm|lam|nộp|nop)\\s+)bt\\b");
    public static final Pattern BTVN = Pattern.compile("(?iuU)\\bbtvn\\b");
    public static final Pattern NHAC_REMIND_MK_TO = Pattern.compile("(?iu)^(?:nhac|nhắc|remind)\\s+(?:t|m|mk|tớ|to|tui|mình|mình ơi)\\s+");
    public static final Pattern REMINDER_PATTERN = Pattern.compile("(?iuU)\\b(\\d{1,2})[hg]([0-5]\\d)p\\b");
    public static final Pattern REMINDER_PATTERN_2 = Pattern.compile("(?iuU)\\b(\\d{1,2})[hg]r\\b");
    public static final Pattern TIENG_NX_NUA = Pattern.compile("(?iuU)\\b(\\d{1,2})\\s*(?:h|g|tieng|tiếng)\\s*(?:nx|nua|nữa)\\b");
    public static final Pattern PH_PHUT_MINS_NUA = Pattern.compile("(?iuU)\\b(\\d{1,3})\\s*(?:ph|phut|p|mins?)\\s*(?:nua|nữa|nx)\\b");
    public static final Pattern NUA_NX = Pattern.compile("(?iuU)\\b(\\d{1,3})\\s*['’]\\s*(?:nua|nữa|nx)\\b");
    public static final Pattern HNGAY_HANGNGAY = Pattern.compile("(?iuU)\\b(?:hngay|hangngay)\\b");
    public static final Pattern CNAY_CH_NAY_CHIEUNAY = Pattern.compile("(?iuU)\\b(?:cnay|ch nay|chieunay)\\b");
    public static final Pattern TNAY_NAY_TOINAY = Pattern.compile("(?iuU)\\b(?:tnay|t nay|toinay)\\b");
    public static final Pattern CMAI_CH_MAI = Pattern.compile("(?iuU)\\b(?:cmai|ch mai)\\b");
    public static final Pattern SMAI_MAI = Pattern.compile("(?iuU)\\b(?:smai|s mai)\\b");
    public static final Pattern NGMAI_NGAYMAI_NG_MAI = Pattern.compile("(?iuU)\\b(?:ngmai|ngaymai|ng mai|nmai)\\b");
    public static final Pattern HNAY_NAY_HOMNAY = Pattern.compile("(?iuU)\\b(?:hnay|h\\.nay|homnay)\\b");
    public static final Pattern DAT_LICH_HEN_GIO = Pattern.compile("(?iu)^(?:đặt lịch|dat lich|hẹn giờ|hen gio|tạo nhắc|tao nhac|remind)\\s+");

    private ChatLanguagePatterns() {
    }
}
