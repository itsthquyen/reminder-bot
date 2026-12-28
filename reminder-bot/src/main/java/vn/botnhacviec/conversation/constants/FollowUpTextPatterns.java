package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu FollowUpText dùng để nhận ý. Biên dịch sẵn một lần. */
public final class FollowUpTextPatterns {

    public static final String F = "(?iuU)";
    public static final String BASE = "à ạ á ơ ờ ừ ừm ưm uh ừa ok oke okie oki ơi thôi mà đi nhé nha nhá nhen nghen nghe hen hỉ hè hí hề ha ik ie nka nhoa nhỉ bạn b bot má vs với dùm giùm giúp hộ cho mình tôi tui t tớ mk luôn lun "
            + "cơ chứ lận đấy đó vậy nữa nx lại thì là mới ms đúng trúng hơn cái vừa này kia nãy hồi nhầm lộn sai quên ý hẳn xíu tí chút còn và";
    public static final String CHANGE = "để lấy chốt đổi dời dịch chuyển sửa chỉnh set update cập nhật nhích đẩy hoãn lùi lui đặt thành sang qua qa tới đến về lên xuống kéo tính lệnh ghi";
    // ------------------------------------------------------------------ giờ và ngày

    public static final String PART = "(?:sáng|trưa|chiều|tối|đêm)";
    public static final Pattern TIMEY = Pattern.compile(F + "(?<![\\p{L}\\d/.,#])(?:"
            + "\\d{1,2}(?:[hg:]\\d{2}|[hg])(?: (?:" + PART + "|sang|trua|chieu|toi|dem)(?![\\p{L}]))?|\\d{1,2} (?:giờ|gio)(?: \\d{1,2}(?: ?(?:phút|phut))?)?(?: (?:rưỡi|ruoi))?(?: (?:" + PART + "|sang|trua|chieu|toi|dem)(?![\\p{L}]))?|\\d{1,2} (?:rưỡi|ruoi)(?: " + PART + ")?"
            + "|(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)(?: (?:tuần|tuan) (?:sau|tới|toi|này|nay))?|t[2-7]|chủ nhật|chu nhat|cn"
            + "|(?:" + PART + " )?(?:ngày mai|ngay mai|ngày kia|ngay kia|ngày mốt|ngay mot|mai|mốt|hôm nay|hom nay)|" + PART + " nay"
            + "|(?:ngày |ngay )?\\d{1,2}/\\d{1,2}(?:/\\d{4})?|(?:ngày|ngay) \\d{1,2}(?: (?:tháng|thang) \\d{1,2})?|\\d{1,2} (?:tháng|thang) \\d{1,2}"
            + "|(?:cuối|cuoi) (?:tuần|tuan)|(?:đầu |dau )?(?:tuần|tuan) (?:sau|tới|toi)|(?:buổi )?" + PART + ")(?![\\p{L}\\d])");
    public static final Pattern CLOCK = Pattern.compile(F + "\\d{1,2}(?:[hg:]| ?giờ| ?gio| rưỡi| ruoi)");
    public static final Pattern DATE = Pattern.compile(F + "(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|\\bt[2-7]\\b|chủ nhật|chu nhat|\\bcn\\b|mai|mốt|kia|\\bnay\\b|\\d/\\d|ngày \\d|ngay \\d|tháng|thang|tuần|tuan");
    public static final Pattern DURATION = Pattern.compile(F + "(?<![\\p{L}\\d])(?:(nửa|nua|một|mot|\\d{1,3}) ?(tiếng|tieng|giờ|gio|phút|phut|ph|p|ngày|ngay|tuần|tuan)(?: (rưỡi|ruoi))?|(tiếng|tieng)(?= (?:nữa|nua|sau)))(?![\\p{L}\\d])");

    // left
    public static final Pattern NOT_CONTENT_CHARS = Pattern.compile("[^\\p{L}\\d/#:]+");
    public static final Pattern LUC_NAY_HOI = Pattern.compile("lúc nãy|luc nay|hồi nãy|hoi nay");
    public static final Pattern VUA_ROI = Pattern.compile("\\bvừa rồi\\b|\\bvua roi\\b");

    // marked
    public static final Pattern NHAM_MOI_DUNG_TRUNG = 
            Pattern.compile(".*\\b(?:nham|moi dung|moi trung|co|chu|lon|sai|khong phai|doi|doi lai|sua|y minh|lich|dung ra)\\b.*|^(?:a|ma|u|thoi)\\b.*");

    // days
    public static final Pattern CUOI_TUAN = Pattern.compile(".*\\bcuoi tuan\\b.*");
    public static final Pattern NGAY_THUONG_LAM_VIEC = Pattern.compile(".*\\bngay (?:thuong|lam viec|trong tuan)\\b.*");
    public static final Pattern THU_HAI_BA_TU = 
            Pattern.compile("\\b(?:thu |t)([2-7]|hai|ba|tu|nam|sau|bay) (?:den|toi) (?:thu |t)?([2-7]|hai|ba|tu|nam|sau|bay|chu nhat|cn)\\b");
    public static final Pattern CHU_NHAT_CN = Pattern.compile("chu nhat|cn");
    public static final Pattern THU_HAI_BA_TU_2 = Pattern.compile("\\b(?:thu |t)([2-7]|hai|ba|tu|nam|sau|bay)\\b|\\b(chu nhat|cn)\\b");

    // spokenMoney
    public static final Pattern CHI = Pattern.compile("^chi ");

    private FollowUpTextPatterns() {
    }
}
