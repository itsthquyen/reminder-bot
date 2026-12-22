package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ReminderPhraseTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ReminderPhraseTranslatorPatterns {

    public static final Pattern SHIFT = Pattern.compile("^(?:(.*?) ?)??\\b(doi|lui|day|hoan|don|nhich|keo|tang)?(?: (?:no|cai do|lich do|gio))?(?: (?:lai|len|xuong|ra|them))*(?: (som|tre|muon))?(?: (?:lai|len|hon|them))* (nua|mot|\\d{1,3}) ?(tieng|gio|h|phut|p|ph)(?: (ruoi))?(?: nua| di)*$");
    public static final Pattern MOVE = Pattern.compile("^(?:(.*?) )??(doi|chuyen|lui|hoan|day|cho|sua|don)\\b(?: (?:lich|gio|lai))?(.*?) (sang|qua|thanh|toi|den|lai|ve|vao) (.+)$");
    public static final Pattern BEFORE = Pattern.compile("^(?:nho )?(?:nhac|bao)(?: (?:minh|toi|tui))? (?:truoc|som hon|som)(?: truoc)? (nua|mot|\\d{1,3}) ?(tieng|gio|phut|p|ngay)$");
    public static final Pattern RENAME = Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de)(?: (?:lich|cai) (?:do|nay))? (?:thanh|sang|la) (.+)$");
    // ------------------------------------------------------------------ đặt lịch

    public static final Pattern WAKE = Pattern.compile("^(.*?)\\b(?:danh thuc|goi|keu)(?: (?:minh|toi|tui|t|em|anh))? (day)?\\b ?(.*)$");

    // target
    public static final Pattern CAI_SO_LICH_MUC = Pattern.compile("\\b(?:cai|so|lich|muc)(?: so| thu)? (dau tien|dau|cuoi|\\d{1,2}|nhat|hai|ba)\\b");

    // reminderEdits
    public static final Pattern BAN_TIN_TOM_TAT = 
            Pattern.compile(".*\\b(?:ban tin|tom tat|yen lang|ngan sach|han muc|vi|ghi chu)\\b.*|.*\\b(?:duoc khong|co nen|hay khong)$");
    public static final Pattern LICH_NHAC_BAO_THUC = Pattern.compile(".*\\b(?:lich|nhac|bao thuc|hen)\\b.*");
    public static final Pattern DOI_CHUYEN_LUI_HOAN = Pattern.compile(".*\\b(?:doi|chuyen|lui|hoan|day|huy|xoa)\\b.*");
    public static final Pattern CHO_NO_LICH_DO = Pattern.compile("^(?:cho no |cho |lich do |cai do )?lap(?: lai)? (?:hang|moi) (ngay|tuan|thang)$");
    public static final Pattern CHI_NHAC_VAO_TU = 
            Pattern.compile("^(?:chi nhac|nhac) (?:vao )?((?:tu )?(?:thu|t[2-7]|chu nhat|cn|ngay trong tuan|cac ngay).*?)(?: thoi)$");
    public static final Pattern CHO_NO_LICH_DO_2 = 
            Pattern.compile("^(?:cho no |cho |lich do |cai do )?lap(?: lai)?(?: vao)? ((?:tu )?(?:thu|t[2-7]|chu nhat|cn|cac ngay|ngay thuong|ngay lam viec|cuoi tuan)\\b.*?)(?: (?:hang|moi) tuan)?$");
    public static final Pattern RIENG_CON_CHI_THU = 
            Pattern.compile("^(?:rieng|con|chi rieng) (?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|t([2-7])|(chu nhat|cn))(?: (?:hang tuan|moi tuan))?(?: thi)?(?: (?:la|doi (?:thanh|sang|qua)|nhac|luc|vao))* (.+)$");
    public static final Pattern MAI_NGAY_HOM_NAY = 
            Pattern.compile("(?:mai|ngay mai|hom nay|bua nay|lan toi|lan nay)(?: thi)?(?: cho)? (?:nghi|khoi|bo qua|bo|khong can)(?: (?:nhac|mot|1|bua|buoi|hom|lan|di))*");
    public static final Pattern NGAY_MAI = Pattern.compile("(?:ngay )?mai\\b.*");
    public static final Pattern DOI_CHUYEN_LUI_HOAN_2 = 
            Pattern.compile(".*\\b(?:doi|chuyen|lui|hoan|huy|xoa)\\b.*\\b(?:ca hai|ca 2|tat ca|het|ca ba|toan bo)\\b.*");
    public static final Pattern KHOAN_CHI_TIEU_NO = Pattern.compile(".*\\b(?:khoan|chi|tieu|no)\\b.*");
    public static final Pattern SANG_QUA_THANH_TOI = Pattern.compile(".*\\b(?:sang|qua|thanh|toi|truoc)\\b.*");
    public static final Pattern KHONG_PHAI_MA_LA = Pattern.compile("^(?:a |u |o )?khong phai (.+?) ma (?:la )?(.+)$");
    public static final Pattern THOI_NHAM_SUA_LAI = Pattern.compile(EverydayTextPatterns.F + "^(?:à|ừ|thôi|nhầm|sửa lại|là)[, ]+");
    public static final Pattern THOI_HUY_DI = Pattern.compile("(?:thoi )?huy(?: di)?");
    public static final Pattern THOI_HUY_XOA_BO = Pattern.compile("^(?:thoi |a |u )?(?:huy|xoa|bo|dung|ngung|khoi|tat|dep|khong can|khoi can)\\b.*");
    public static final Pattern KHOAN_CHI_TIEU_NO_2 = Pattern.compile(".*\\b(?:khoan|chi|tieu|no|chuyen di|hoa don|nhac nho gi)\\b.*");
    public static final Pattern NUA_DI_NHE = Pattern.compile("\\b(?:nua|di|nhe)$");
    public static final Pattern THOI_HUY_XOA_BO_2 = 
            Pattern.compile("^(?:thoi |a |u )?(?:huy|xoa|bo|dung|ngung|khoi|tat|dep|khong can|khoi can)(?: bo)? ?");
    public static final Pattern CAI = Pattern.compile(".*\\bcai\\b.*");

    // move
    public static final Pattern CUNG_GIO_CU_NHU = Pattern.compile(EverydayTextPatterns.F + "[, ]*\\b(?:cùng giờ|cung gio|giờ cũ|như cũ)\\b");
    public static final Pattern TR_TRIEU_NGHIN = Pattern.compile(".*\\d ?(?:k|đ|tr|triệu|nghìn)\\b.*");
    public static final Pattern TUAN_SAU_TOI = Pattern.compile("tuan (?:sau|toi)");

    // moveTo
    public static final Pattern DAU_TUAN_SAU_TOI = Pattern.compile(EverydayTextPatterns.F + "\\b(?:đầu|dau) (?:tuần|tuan) (?:sau|tới|toi)\\b");
    public static final Pattern THANG = Pattern.compile("\\bthang\\b");
    public static final Pattern TRUA = Pattern.compile("\\btrua\\b");
    public static final Pattern SANG = Pattern.compile("\\bsang\\b");
    public static final Pattern CHIEU = Pattern.compile("\\bchieu\\b");
    public static final Pattern TOI = Pattern.compile("\\btoi\\b");
    public static final Pattern CUOI = Pattern.compile("\\bcuoi\\b");
    public static final Pattern TUAN = Pattern.compile("\\btuan\\b");
    public static final Pattern RUOI = Pattern.compile("\\bruoi\\b");
    public static final Pattern GIO = Pattern.compile("\\bgio\\b");
    public static final Pattern HOM = Pattern.compile("\\bhom\\b");
    public static final Pattern NGAY = Pattern.compile("\\bngay\\b");
    public static final Pattern CHU_NHAT = Pattern.compile("\\bchu nhat\\b");
    public static final Pattern THU = Pattern.compile("\\bthu (?=[2-7hbtns])");
    public static final Pattern GIO_RUOI = Pattern.compile(EverydayTextPatterns.F + ".*\\d ?(?:gio|ruoi)\\b.*");

    // reminderCreation
    public static final Pattern MAI_MOT_HOM_NAY = 
            Pattern.compile(".*(?:\\d|\\b(?:mai|mot|hom nay|toi nay|chieu nay|thu|chu nhat|gio|tieng|phut)\\b).*");
    public static final Pattern MAY_GIO_LUC_NAO = Pattern.compile(".*\\b(?:may gio|luc nao|khi nao|bao gio)\\b.*");
    public static final Pattern KHONG_CHUA_DUNG_KHOI = Pattern.compile("(?U).*\\b(?:không|chưa|đừng|khỏi)\\b.*");
    public static final Pattern XIN_VUI_LONG_LAM = Pattern.compile(EverydayTextPatterns.F + "^(?:(?:xin vui lòng|vui lòng|làm ơn|hãy|xin) )+");
    public static final Pattern MINH_TOI_CAN_MUON = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:(?:mình|tôi) (?:cần|muốn) )?(?:cài đặt |đặt |cài |hẹn |tạo |để |bật )?(?:giúp |cho )?(?:mình |tôi )?(?:một |1 )?(?:cái )?báo thức(?: cho)?(?: mình| tôi)?(?: lúc| vào)? (.+)$");
    public static final Pattern DE_DI_LAM = Pattern.compile(EverydayTextPatterns.F + ".*\\b(?:để|đi|làm)\\b.*");
    public static final Pattern DAT_CAI_HEN_GIO = Pattern.compile(EverydayTextPatterns.F + "^(?:đặt |cài )?hẹn giờ (\\d{1,3}) ?(phút|p|tiếng|giờ)(.*)$");
    public static final Pattern DAT_TAO_THEM_LEN = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:đặt|tạo|thêm|lên)(?: giúp| cho| hộ)?(?: mình| tôi)?(?: một| cái| 1)? (?:lịch trình|lịch hẹn|cuộc hẹn|lịch)(?: mới)?(?: cho| vào| để| về)? (.+)$");
    public static final Pattern DAT_TAO_LICH = Pattern.compile("^(?:dat|tao) lich \\d.*");
    public static final Pattern DAT_TAO_THEM_LEN_2 = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:đặt|tạo|thêm|lên lịch|lên)(?: cho mình| cho tôi| giúp mình)?(?: một| 1)? ((?:cuộc họp|cuộc gặp|buổi họp|buổi hẹn|cuộc gọi|sự kiện) .+)$");
    public static final Pattern THEM_MOT_VAO_LICH = Pattern.compile(EverydayTextPatterns.F + "^thêm (?:một )?(.+?) vào lịch(?: của (?:mình|tôi))?(?: (.+))?$");
    public static final Pattern MINH_TOI_CAN_MUON_2 = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:mình|tôi) (?:cần|muốn|phải) (?:thức )?dậy (?:lúc |vào )?(.+)$");
    public static final Pattern DAT_TAO_THEM_CAI = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:đặt|tạo|thêm|cài)(?: cho mình| cho tôi| giúp mình)?(?: một| cái)? (?:lời )?(?:nhắc nhở|nhắc)(?: mới)?(?: cho| vào| rằng| để| về)? (.+)$");
    public static final Pattern RANG_TOI_MINH_CO = Pattern.compile(EverydayTextPatterns.F + "\\brằng (?:tôi|mình) (?:có )?");
    public static final Pattern DANH_THUC_GOI_KEU = Pattern.compile("(?U).*\\b(?:đánh thức|gọi|kêu)\\b.*");
    public static final Pattern GOI_KEU_MINH_TOI = Pattern.compile("(?U).*\\b(?:gọi|kêu) (?:mình|tôi|tui|t|em|anh) .*");
    public static final Pattern TOI_MINH_CAN_MUON = Pattern.compile(EverydayTextPatterns.F + "^(?:tôi |mình )?(?:cần|muốn|nhờ|làm ơn)(?: bạn| bot)?$");
    public static final Pattern NHO = Pattern.compile(EverydayTextPatterns.F + "\\bnhớ$");
    public static final Pattern LUC_VAO_MAI_SANG = Pattern.compile(EverydayTextPatterns.F + "^(?:lúc|vào|\\d|mai|sáng).*");
    public static final Pattern NHAC_DAT_LICH_HEN = Pattern.compile(".*\\b(?:nhac|dat lich|hen gio)\\b.*");
    public static final Pattern NHAC_NHO_DAT_HEN = Pattern.compile("^(?!nhac|nho|dat|hen|bot).*\\bnhac(?: (?:minh|toi|tui))?(?: truoc \\d.*)?$");
    public static final Pattern NHAC_MINH_TOI_TRUOC = Pattern.compile(EverydayTextPatterns.F + "[, ]*\\bnhắc (?:mình |tôi )?(?=trước \\d)");
    public static final Pattern NHO_NHAC_MINH_TOI = Pattern.compile(EverydayTextPatterns.F + "[, ]*\\b(?:nhớ )?nhắc(?: mình| tôi| tui)?$");

    private ReminderPhraseTranslatorPatterns() {
    }
}
