package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu ReminderLanguage dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ReminderLanguagePatterns {

    public static final String FLAG="(?iuU)";
    public static final String WD="(?:(?:thứ|thu) *(?:[2-7]|hai|ba|tư|tu|năm|nam|sáu|sau|bảy|bay)|t[2-7]|chủ nhật|chu nhat|cn)";
    public static final Pattern RANGE=Pattern.compile(FLAG+"\\b(?:(?:từ|tu) )?("+WD+") *(?:đến|den|tới|toi|–|-) *("+WD+")\\b");
    public static final Pattern NEXT_MONTH=Pattern.compile(FLAG+"\\b(?:(?:ngày|ngay|mùng|mung) (\\d{1,2})|(đầu|dau|cuối|cuoi)) (?:tháng|thang) (sau|tới|toi|này|nay)\\b");
    public static final Pattern AMPM=Pattern.compile(FLAG+"\\b(1[0-2]|0?[1-9])(?:[:hg]([0-5]\\d))? *(am|pm)\\b");
    public static final Pattern NUMBER=Pattern.compile(FLAG+"\\b(một|hai|ba|bốn|năm|sáu|bảy|tám|chín|mười|mười một|mười hai|mười lăm|hai mươi|ba mươi) (?=giờ\\b|tiếng\\b|phút\\b|rưỡi\\b)");

    // day
    public static final Pattern THU = Pattern.compile("^(?:thu *|t)");

    // normalize
    public static final Pattern BAO_TRUOC = Pattern.compile(FLAG+"\\b(?:báo|bao) truoc (?=\\d)");
    public static final Pattern NHAC_BAO_MINH_TOI = Pattern.compile(FLAG+"\\b(?:nhắc|nhac|báo|bao) (?:mình |tôi |toi |minh )?trước (?=\\d)");
    public static final Pattern TIENG_GIO_SAU = Pattern.compile(FLAG+"\\b(\\d+) *(?:tiếng|tieng|giờ|gio|h) sau\\b");
    public static final Pattern PHUT_PH_SAU = Pattern.compile(FLAG+"\\b(\\d+) *(?:phút|phut|ph|p) sau\\b");
    public static final Pattern SAU_TRONG_PH_PHUT = Pattern.compile(FLAG+"\\b(?:sau|trong) (\\d+) *(?:ph|phút|phut|p|mins?)\\b");
    public static final Pattern CU_MOI_GIO_TIENG = Pattern.compile(FLAG+"\\b(?:cứ|cu|mỗi|moi) (?:giờ|tiếng|gio|tieng) (?:một lần|1 lần|mot lan)\\b");
    public static final Pattern LUC_SANG_TRUA_CHIEU = Pattern.compile(FLAG+"\\b(?:lúc |luc )?(\\d{1,2})r (?=sáng|trưa|chiều|tối|sang|trua|chieu|toi)");
    public static final Pattern DUNG_GIO = Pattern.compile(FLAG+"\\b(?:đúng|dung) (?=\\d{1,2}(?:h|g|:| giờ))");
    public static final Pattern NUA_TIENG_GIO = Pattern.compile(FLAG+"\\b(?:nửa tiếng|nửa giờ|nua tieng|nua gio) (?:nữa|nua)\\b");
    public static final Pattern SAU_TRONG_NUA_TIENG = 
            Pattern.compile(FLAG+"\\b(?:sau |trong )(?:nửa tiếng|nửa giờ|nua tieng|nua gio)(?: nữa| nua)?\\b");
    public static final Pattern MOI_CU_NUA_TIENG = Pattern.compile(FLAG+"\\b(?:mỗi|cứ|moi|cu) (?:nửa tiếng|nửa giờ|nua tieng|nua gio)\\b");
    public static final Pattern CU_MOI_PHUT_TIENG = 
            Pattern.compile(FLAG+"\\b(?:cứ |cu |mỗi |moi )?(\\d+) *(phút|phut|tiếng|tieng|giờ|gio|ngày|ngay|tuần|tuan) (?:một|mot|1) (?:lần|lan)\\b");
    public static final Pattern CACH_NGAY_HAI_MOT = Pattern.compile(FLAG+"\\b(?:cách ngày|cach ngay|hai ngày một lần)\\b");
    public static final Pattern MOI_SANG_TRUA_CHIEU = Pattern.compile(FLAG+"\\b(?:mỗi|moi) (sáng|trưa|chiều|tối|đêm) ("+WD+")\\b");
    public static final Pattern SANG_TRUA_CHIEU_TOI = 
            Pattern.compile(FLAG+"\\b(sáng|trưa|chiều|tối|đêm|sang|trua|chieu|toi|dem) (?:nào cũng|nao cung)\\b");
    public static final Pattern NAO_CUNG = Pattern.compile(FLAG+"\\b("+WD+") (?:nào cũng|nao cung)\\b");
    public static final Pattern MOI_HANG_TUAN_VAO = Pattern.compile(FLAG+"\\b(?:mỗi|hàng|hằng|hang|moi) (?:tuần|tuan) (?:vào |vao )?(?="+WD+"\\b)");
    public static final Pattern THANG_NAO_CUNG_VAO = Pattern.compile(FLAG+"\\b(?:tháng nào cũng|thang nao cung) (?:vào |vao )?");
    public static final Pattern MUNG_MONG = Pattern.compile(FLAG+"\\b(?:mùng|mồng|mung|mong) (?=\\d{1,2}\\b)");
    public static final Pattern DAU_MOI_THANG = Pattern.compile(FLAG+"\\b(?:đầu|dau) (?:mỗi tháng|moi thang)\\b");
    public static final Pattern NGAY_CUOI_CUNG_CUA = 
            Pattern.compile(FLAG+"\\b(?:ngày |ngay )?(?:cuối|cuoi)(?: cùng| cung)? (?:của |cua )?(?:(?:mỗi|moi) tháng|moi thang|(?:tháng|thang) (?:hàng tháng|hằng tháng|hang thang|nào cũng|nao cung))\\b");
    public static final Pattern TU_THU_2_DEN = Pattern.compile(FLAG+"\\b(?:từ |tu )?(?:thứ |thu )?2 (?:đến|den|tới|toi) 6\\b");
    public static final Pattern MOI_CAC_HANG_NGAY = 
            Pattern.compile(FLAG+"\\b(?:(?:mỗi|các|hằng|hàng|moi|cac|hang) )?(?:ngày làm việc|ngay lam viec|ngày trong tuần|ngay trong tuan|ngày thường|ngay thuong)\\b");
    public static final Pattern THU_2 = Pattern.compile(FLAG+"\\b(?:thứ |thu )?([23])[-,]([45])[-,]([67])\\b");
    public static final Pattern DAU_MOI_TUAN_HANG = Pattern.compile(FLAG+"\\b(?:đầu mỗi tuần|dau moi tuan|đầu tuần hàng tuần|đầu tuần hằng tuần)\\b");
    public static final Pattern MOI_HANG_CUOI_TUAN = Pattern.compile(FLAG+"\\b(?:mỗi|moi|hàng|hằng|hang) (?:cuối tuần|cuoi tuan)\\b");
    public static final Pattern MOI_NGAY_HANG_TRU = 
            Pattern.compile(FLAG+"\\b(?:mỗi ngày|hàng ngày|hằng ngày|moi ngay|hang ngay) (?:trừ|tru) (?:chủ nhật|chu nhat|cn)\\b");
    public static final Pattern MOI_NGAY_HANG_NAO = 
            Pattern.compile(FLAG+"\\b(?:mỗi ngày|hàng ngày|hằng ngày|ngày nào cũng|moi ngay|hang ngay) (?:trừ|tru) (?:thứ 7 và chủ nhật|thứ bảy và chủ nhật|cuối tuần|t7 va cn|t7 và cn)\\b");
    public static final Pattern CU_THU_CN_CHU = Pattern.compile(FLAG+"\\b(?:cứ|cu) (?=thứ |thu |t[2-7]|cn\\b|chủ nhật|sáng |tối |chiều |trưa )");
    public static final Pattern CU_MOI = Pattern.compile(FLAG+"\\b(?:cứ|cu) (?:mỗi|moi) ");
    public static final Pattern LAP_LAI_DINH_KY = 
            Pattern.compile(FLAG+"\\b(?:lặp lại|lap lai|định kỳ|dinh ky) (?:vào |vao )?(?=(?:mỗi|moi|hằng|hàng|hang|cứ|cu) )");
    public static final Pattern VAO_LUC_GIO_THU = 
            Pattern.compile(FLAG+"\\b(?:vào|vao) (?:lúc |luc )?(?=\\d{1,2}(?:h|g|:| giờ)|thứ |chủ nhật|ngày |mỗi |buổi )");
    public static final Pattern NGAY_MOT_BUA = Pattern.compile(FLAG+"\\b(?:ngày mốt|ngay mot|bữa mốt|bua mot)\\b");
    public static final Pattern NHE_NHA_VOI_GIUM = 
            Pattern.compile(FLAG+"(?:,? (?:nhé|nha|với|giùm mình|giúp tôi|cho mình|được không|được ko))?[?!.]+$");
    public static final Pattern HAY_LAM_ON_NHAC = Pattern.compile(FLAG+"^(?:hãy|làm ơn|lam on) (?=nhắc|nhac)");
    public static final Pattern HAY_LAM_ON_NHO = 
            Pattern.compile(FLAG+"^(?:hãy |hay |làm ơn |lam on |nhớ |nho )?(?:nhắc|nhac)(?: (?:cho|giúp|giùm|hộ|dùm|giup|gium|ho|dum))? (?:tôi|toi|minh|mình|tui|tớ|em|t|mk)(?: (?:giúp|giùm|hộ|dùm|với|giup|gium|dum))? +");
    public static final Pattern HAY_LAM_ON_TAO = 
            Pattern.compile(FLAG+"^(?:hãy |hay |làm ơn |lam on )?(?:tạo |tao |đặt |dat )?(?:lời nhắc|loi nhac|báo thức|bao thuc|lịch nhắc|lich nhac|nhắc lại|nhac lai)(?: (?:cho|giúp|giùm|hộ|giup|gium|ho))? +");
    public static final Pattern GIO_MUOI_LAM_15 = Pattern.compile(FLAG+"\\b(\\d{1,2}) giờ (?:mười lăm|15) (?:phút )?(?=sáng|trưa|chiều|tối)");
    public static final Pattern RUOI = Pattern.compile(FLAG+"\\b(\\d{1,2}) (?:rưỡi|ruoi)\\b");

    private ReminderLanguagePatterns() {
    }
}
