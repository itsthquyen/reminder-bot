package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ReminderFollowUpResolver dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ReminderFollowUpResolverPatterns {

    public static final Pattern PAST = Pattern.compile("(?U).*\\b(?:hôm qua|hôm trước|hôm kia|tối qua|sáng qua|chiều qua|bữa trước|bình thường|hồi trước|mọi khi|trước đây|hom qua|hom truoc)\\b.*");

    // fired
    public static final Pattern UH_OK_OKE_BIET = Pattern.compile("(?:u |uh |ok |oke )?(?:biet roi|nho roi|cam on.*|ok|oke|okie|u|uh|vang|da)");
    public static final Pattern XONG_ROI_DONE_HOAN = Pattern.compile(".*\\b(?:xong|roi|done|hoan thanh|da lam)\\b.*");
    public static final Pattern CHUA_KHONG_NUA_LAI = Pattern.compile(".*\\b(?:chua|khong|nua|lai|mai|sao)\\b.*");
    public static final Pattern NGHI_KHOI_KHONG_CAN = Pattern.compile(".*\\b(?:nghi|khoi|khong can)\\b.*");
    public static final Pattern LAT_TI_CHUT_TEO = Pattern.compile(".*\\b(?:lat|ti|chut|teo|sau)\\b.*");
    public static final Pattern NUA_NHAC_SAU = Pattern.compile(".*\\b(?:nua|nhac|sau)\\b.*");
    public static final Pattern VAN_CHUA_XONG_LAM = 
            Pattern.compile("(?:van )?(?:chua|chua (?:xong|lam|duoc|lam duoc|kip|lam kip|lam xong))(?: nua| dau| a| nhe)*");

    // of
    public static final Pattern SANG_TRUA_CHIEU_TOI = Pattern.compile(FollowUpTextPatterns.F + "\\b(?:sáng|trưa|chiều|tối|đêm)\\b");

    // refer
    public static final Pattern CAI_LICH_VIEC_MUC = 
            Pattern.compile("\\b(?:cai|lich|viec|muc|so)(?: so| thu)? (dau tien|dau|nhat|hai|ba|bon|sau cung|cuoi cung|cuoi|sau|[1-9])\\b(?!h|:|/| gio| ruoi| tieng| phut)");
    public static final Pattern HOUSE = Pattern.compile("(?iu)\\s*nhà$");
    public static final Pattern BY_NUMBER = Pattern.compile(".*(?:\\bso |\\d)\\S*");
    public static final Pattern HAI_BA_SAU = Pattern.compile(".* (?:hai|ba|sau)");
    public static final Pattern CAI_LICH_KIA_CON = Pattern.compile("\\b(?:cai |lich )(?:kia|con lai)\\b");
    public static final Pattern CAI_LICH_LUC_GIO = 
            Pattern.compile("\\b(?:cai |lich )?(?:luc )?(\\d{1,2})(?:h|g|:| gio)(\\d{2})?(?= (?:doi|doi lich|chuyen|sang(?= \\S)|thanh|dat)|$)");
    public static final Pattern THOI_HUY_XOA_BO = Pattern.compile("^(?:thoi )?(?:huy|xoa|bo|khoi).*");
    public static final Pattern CAI_LICH_BUOI_SANG = 
            Pattern.compile("\\b(?:cai |lich )(?:buoi )?(sang|trua|chieu|toi)\\b(?= (?:doi|chuyen|sang|thanh|huy|bo)|$)");

    // reminder
    public static final Pattern NEU_GIA_SU_KHONG = Pattern.compile(".*\\b(?:neu|gia su|khong biet|ngan sach|khoan|ban tin|vi)\\b.*");
    public static final Pattern THEM_GHI_CHU = Pattern.compile("(?:them ghi chu|ghi chu them)\\b.*");
    public static final Pattern HUY_XOA_BO_KHOI = 
            Pattern.compile(".*\\b(?:huy|xoa|bo|khoi|dung nhac|go|dep|tat|dung lai|ngung|khong can|ko can|k can|hong can|khong nhac)\\b.*");
    public static final Pattern THI = Pattern.compile(".*\\d.*|.*\\bthi\\b.*");
    public static final Pattern HUY_XOA_BO = Pattern.compile(".*\\b(?:huy|xoa|bo)\\b.*");
    public static final Pattern NHAC_BAO = Pattern.compile(".*\\b(?:nhac|bao)\\b.*");
    public static final Pattern TRUOC_SOM = Pattern.compile(".*\\b(?:truoc|som)\\b.*");
    public static final Pattern HANG_MOI_THEO_DINH = 
            Pattern.compile("\\b(?:(?:hang|moi|hằng|theo|dinh ky) (ngay|tuan|thang)|(ngay|hom|tuan|thang) nao cung|daily)\\b");
    public static final Pattern BAY_GIO_LA_MAY = Pattern.compile("(?:bay gio )?(?:la )?may gio roi.*|gio la may gio.*");
    public static final Pattern MAY_NAO_GI_CHUA = Pattern.compile(".*\\b(?:may|nao|gi|chua|xem|doc|nhac lai)\\b.*");
    public static final Pattern MAY_GIO_KHI_NAO = Pattern.compile(".*\\b(?:may gio|khi nao|luc nao|hom nao|ngay nao)\\b.*");
    public static final Pattern TOI_DEN_SANG_THANH = Pattern.compile(".*\\b(?:toi|den|sang|thanh|luc)\\b.*\\d.*");
    public static final Pattern LUI_TRE_MUON_SOM = Pattern.compile(".*\\b(?:lui|tre|muon|som|hoan|cham|them|cong) .*(?:tieng|phut|ngay|tuan|p)\\b.*");
    public static final Pattern LUI_TRE_MUON_SOM_2 = Pattern.compile(".*\\b(?:lui|tre|muon|som|them|cong|cham|hoan) (?:lai |hon |len |them )?\\d.*");
    public static final Pattern LUI_TRE_MUON_SOM_3 = Pattern.compile(".*\\b(?:lui|tre|muon|som|hoan|cham|them|cong|day|keo|noi|doi|len|xuong)\\b.*");
    public static final Pattern NHAC_BAO_2 = Pattern.compile(".*\\b(?:nhac|bao) .*");
    public static final Pattern SOM = Pattern.compile(".*\\bsom\\b.*");
    public static final Pattern DAY_KEO_DOI_DUA = Pattern.compile(".*\\b(?:day|keo|doi|dua)?.*\\blen\\b.*");
    public static final Pattern LUI_TRE_MUON = Pattern.compile(".*\\b(?:lui|tre|muon)\\b.*");
    public static final Pattern CHUA_KHONG_DUOC = Pattern.compile(".*\\b(?:chua|khong|duoc)\\b.*");
    public static final Pattern ROI_HA_SAO_DAY = Pattern.compile(FollowUpTextPatterns.F + ".* (?:rồi|roi)(?: à| hả| sao| đấy)?$");
    public static final Pattern CUNG_VAY_THE_NHAC = 
            Pattern.compile(".*\\b(?:cung vay|cung the|cung nhac|cung$|y vay|y nhu|nhu vay|y the)\\b.*|^(?:ca|them|dat them|copy sang) .*\\bnua$|^(?:ca|them|dat them) .*");
    public static final Pattern CON_VA_THEM_TIEN = Pattern.compile("^(?:a )?(?:con|va|them|tien the|ca)\\b.*|.*\\bnua(?: nhe| nha)?$");
    public static final Pattern NUA_NHE_NHA = Pattern.compile(FollowUpTextPatterns.F + "(?:[\\s,]|(?<=\\s)(?:nữa|nhé|nha))+$");
    public static final Pattern CON_VA_CA_THEM = 
            Pattern.compile(FollowUpTextPatterns.F + "^(?:[\\s,:]|(?:à|còn|và|cả|thêm|đặt|nhắc|tiện thể|cái|nữa|lịch|mình|cho|giúp)(?=[\\s:]))+");
    public static final Pattern MAI_HOM_NAY_THU = 
            Pattern.compile(FollowUpTextPatterns.F + "\\b(?:mai|hôm nay|thứ \\S+|ngày \\S+)\\b.*\\b(?:dời|đổi|chuyển|sang)\\b");
    public static final Pattern DOI_CHUYEN_SANG_QUA = Pattern.compile(FollowUpTextPatterns.F + "\\b(?:dời|đổi|chuyển|sang|qua|thành)\\b(.*)$");

    // content
    public static final Pattern VA_THOI_NHO_MANG = 
            Pattern.compile("^(?:a |va |thoi )*(?:nho (?=mang|cam|dem|chuan bi|in |xin )|them ghi chu |ghi chu them:? |note them |ghi them |bo sung |nhac ca |nhac luon |nhac them |kem theo(?: la)? |them(?: la)? |va (?=mang|cam|dem))(?:la |nho )?(.+?)(?: nua| nhe| nha)*$");
    public static final Pattern VA_MANG_CAM_DEM = Pattern.compile("^va ((?:mang|cam|dem|chuan bi|nho) .+?)(?: nua| nhe| nha)*$");
    public static final Pattern CHO_MINH_NHAM_THOI = 
            Pattern.compile("^(?:cho minh |a |nham[, ]+|thoi )*(?:(?:doi|sua|ghi|dat|chinh)(?: lai)? )?(?:(?:noi dung|ten|viec|tieu de)(?: lai)?(?: thanh| la| sang)|(?<=doi |sua |ghi |dat |lai )(?:lai )?(?:thanh|la|bang))(?: lai)? (.+?)(?: nhe| nha| di)*$|^thay bang (.+)$|^(?:doi|sua|ghi|chinh)(?: lai)? (?:thanh|la) (.+?)(?: nhe| nha| di)*$");
    public static final Pattern LA_NHAM_KHONG_PHAI = 
            Pattern.compile("^(?:a la |nham[, ]+(?:la )?|khong phai viec (?:do|nay)[, ]+(?:la )?)(.+?)(?: nhe| nha| moi dung)*$");

    // weekdays
    public static final Pattern NGHI_KHOI_TRU_BO = Pattern.compile(".*\\b(?:nghi|khoi|tru|bo|khong nhac|khong can|thoi|dung)\\b.*");
    public static final Pattern MAI_HOM_NAY_BUA = Pattern.compile(".*\\b(?:mai|hom nay|bua nay|nay)\\b.*");
    public static final Pattern MAI = Pattern.compile(".*\\bmai\\b.*");
    public static final Pattern THU_HAI_BA_TU = 
            Pattern.compile(FollowUpTextPatterns.F + "(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|\\bt[2-7]\\b|chủ nhật|chu nhat|\\bcn\\b");
    public static final Pattern NGHI_KHOI_TRU_BO_2 = Pattern.compile(".*\\b(?:nghi|khoi|tru|bo|khong nhac|khong can|dung)\\b.*");
    public static final Pattern THEM_CA_NUA = Pattern.compile("^(?:them|ca)\\b.*|.*\\bnua$");
    public static final Pattern CHI_NHAC_THOI = Pattern.compile("^(?:chi|chi nhac)\\b.*|.*\\bthoi$|^thoi chi.*");
    public static final Pattern THU_HAI_BA_TU_2 = 
            Pattern.compile("\\b(?:thu|t) ?(?:[2-7]|hai|ba|tu|nam|sau|bay)\\b|\\bchu nhat\\b|\\bcn\\b|\\bcuoi tuan\\b|\\bngay (?:thuong|lam viec|trong tuan)\\b");

    private ReminderFollowUpResolverPatterns() {
    }

    /** Nhắc lại đúng tên việc để báo đã xong. {@code task} đã bỏ dấu. */
    public static Pattern didTask(String task) {
        return Pattern.compile("(?:da |vua |moi )?" + Pattern.quote(task) + "(?: xong)?(?: roi)?(?: nhe| nha)?");
    }
}
