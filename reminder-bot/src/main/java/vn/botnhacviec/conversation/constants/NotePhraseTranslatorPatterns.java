package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu NotePhraseTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class NotePhraseTranslatorPatterns {

    // notebook
    public static final Pattern TIM_KIEM_MO_XEM = 
            Pattern.compile("^(?:tim|kiem|mo|xem|lay)(?: giup| ho| lai| cho)*(?: minh| toi)? (?:file|tep|tai lieu|van ban)(?: ve)? (.+)$");
    public static final Pattern CO_FILE_TEP_TAI = 
            Pattern.compile("^co (?:file|tep|tai lieu) (?:nao |gi )?(?:ve|lien quan den) (.+?)(?: khong| ko| k)?$");
    public static final Pattern CHO_MINH_TOI_XEM = 
            Pattern.compile("(?:cho )?(?:minh |toi )?(?:xem )?(?:cac|nhung|danh sach) (?:tai lieu|file|tep)(?: da luu| cua (?:minh|toi))*");
    public static final Pattern GUI_LUU_THEM_TAI = Pattern.compile(".*\\b(?:gui|luu|them|tai)\\b.*\\b(?:file|tep|pdf|tai lieu|word|excel)\\b.*");
    public static final Pattern LAM_SAO_CACH_THE = Pattern.compile(".*\\b(?:lam sao|cach|the nao|duoc khong|doc duoc|nhu nao)\\b.*");
    public static final Pattern THANG_NAY_CON_NHUNG = 
            Pattern.compile("(?:thang nay )?(?:con )?(?:nhung |cac )?hoa don (?:nao )?(?:chua (?:dong|tra)|phai (?:dong|tra))(?: .*)?|(?:thang nay )?(?:con|co) hoa don nao.*");
    public static final Pattern DA_DONG_TRA_THANH = 
            Pattern.compile("^(?:da )?(?:dong|tra|thanh toan)(?: xong)? (?:tien )?(.+?)(?: thang nay)?(?: roi| xong| xong roi)$");
    public static final Pattern DU_AN_TIEN_DO = 
            Pattern.compile("^(?:du an|tien do) (.+?) (?:toi dau|den dau|the nao|sao|ra sao|duoc bao nhieu)(?: roi)?(?: nhi)?$");
    public static final Pattern CON_NHUNG_VIEC_GI = 
            Pattern.compile("(?:con )?(?:nhung )?viec (?:gi|nao)(?: chua xong| con lai)?(?: trong| cua)?(?: du an)?(?: nay)?|con viec gi chua xong(?: .*)?");
    public static final Pattern MUON_DINH_CAN_DE = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:muon |dinh |can )?(?:de danh|tiet kiem|gom)(?: duoc)? " + EverydayTextPatterns.AMT + " (?:de )?(?:mua |cho )?(.+?) trong (?:vong )?(\\d{1,2}) thang$");
    public static final Pattern BO_GOP_THEM_DUT = 
            Pattern.compile("^(?:bo|gop|them|dut|nap)(?: them)? " + EverydayTextPatterns.AMT + " (?:vao |cho )(?:quy|heo|muc tieu) (.+)$");
    public static final Pattern QUY_DUOC_CO_DANG = 
            Pattern.compile("^quy (.+?) (?:duoc|co|dang co|den dau)(?: " + EverydayTextPatterns.HOW_MUCH + ")?(?: roi)?$");
    public static final Pattern TAO_LAP_BAT_DAU = Pattern.compile("^(?:tao|lap|bat dau) (?:mot )?thoi quen (.+?)(?: moi ngay| hang ngay)?$");
    public static final Pattern DUOC_MAY_BAO_NHIEU = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(.+?) (?:duoc )?(?:may|bao nhieu) (?:ngay|hom|buoi)(?: lien tiep)?(?: roi)?$");
    public static final Pattern SINH_NHAT_LA_KHI = Pattern.compile("^(.+?) sinh nhat (?:la )?(?:khi nao|ngay nao|hom nao|bao gio|luc nao|ngay may)$");
    public static final Pattern CON_BAO_NHIEU_MAY = 
            Pattern.compile("^(?:con )?(?:(?:bao nhieu|may) (?:ngay|hom) nua|bao lau(?: nua)?)(?: la| thi)? (?:toi|den) sinh nhat (.+)$");
    public static final Pattern THANG_NAY_SAU_TOI = 
            Pattern.compile("(?:thang (?:nay|sau|toi)|sap toi|tuan nay) (?:co )?(?:sinh nhat )?(?:cua )?(?:ai|nhung ai).*sinh nhat.*|(?:thang (?:nay|sau|toi)|sap toi|tuan nay) (?:co )?sinh nhat (?:cua )?(?:ai|nhung ai).*|sinh nhat ai.*");
    public static final Pattern NOTEBOOK_PATTERN_2_30_LA_AI = Pattern.compile("^([\\p{L} ]{2,30}) la ai$");
    public static final Pattern VE_TOI_NHA_DEN = 
            Pattern.compile("(?:.*\\b(?:ve toi nha|ve nha|ve den nha|di ve)\\b.*[, ])?(?:ket thuc|dong|chot|xong|het) chuyen(?: di)?(?: .*)?|(?:(?:ve|toi nha|ve nha) roi[, ]+)(?:ket thuc|dong)(?: chuyen)?(?: .*)?");
    public static final Pattern SAP_CHUAN_BI_DI = 
            Pattern.compile("^(?:" + EverydayTextPatterns.ME + ")?(?:sap |chuan bi )?di (.+?)(?: \\d+ ngay)?,? (?:mo|tao|bat dau|lap) (?:so )?chuyen(?: di)?$");
    public static final Pattern BAO_HANH_HAN_DUNG = 
            Pattern.compile("(?U)^(?:bảo hành|hạn (?:dùng|sử dụng|nộp|đăng kiểm)|ngày bắt đầu|nhóm máu|số phòng|mã phòng|số ghế|số bàn|mật khẩu|cỡ giày|size) .+");
    public static final Pattern GI_NAO_MAY_BAO = Pattern.compile(".*\\b(?:gi|nao|may|bao nhieu|dau|khi nao)$");
    public static final Pattern LA_GI_DAU_HET = Pattern.compile(".*\\b(?:la gi|o dau|het han chua)\\b.*");
    public static final Pattern MA_SO_CUA_CONG = 
            Pattern.compile("(?U)^(?:mã|số) (?:cửa|cổng|khóa|khoá|phòng|nhà|két|tủ|vali|hợp đồng|đơn|đơn hàng|vé|khách hàng)\\b[\\p{L} ]{0,30}(?: là)? [\\p{L}\\d-]*\\d[\\p{L}\\d-]*$");
    public static final Pattern MAT_KHAU_DE_GHI = Pattern.compile("(?U)^mật khẩu .+ (?:để|ghi|cất|nằm) (?:ở |trong |dưới |trên ).+");
    public static final Pattern DAU = Pattern.compile(".*\\bdau$");
    public static final Pattern CHO_MINH_TOI_XIN = 
            Pattern.compile("^cho (?:minh |toi )?(?:xin )?(?:so|sdt|so dien thoai)(?: cua)? (?:ong |ba |anh |chi |co |chu |bac )?(.+)$|^so (?:dien thoai )?(?:cua )(.+)$");

    private NotePhraseTranslatorPatterns() {
    }

    public static final Pattern DONE_TODAY = Pattern.compile("^(?:hom nay|nay|bua nay)(?: " + EverydayTextPatterns.ME.strip() + ")? ?(?:da )?(.+?)(?: xong)?(?: roi)?$");
}
