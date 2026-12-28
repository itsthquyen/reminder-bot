package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu NaturalVietnamese dùng để nhận ý. Biên dịch sẵn một lần. */
public final class NaturalVietnamesePatterns {

    public static final Pattern FILLER=Pattern.compile(
        "(?iuU)^(?:(?:ê |này )?bot(?: ơi| oi)?[,! ]+|(?:giúp|giup|hộ|ho) (?:mình|tui|tớ|tôi|toi|t) )+");
    public static final Pattern TAIL=Pattern.compile(
        "(?iuU)(?:[, ]+(?:nha|nhé|nhá|nhe|ạ|hen|nghen|nè|với|giùm|giúp mình|giúp tôi|giùm tui|hộ mình|đi bạn|bot ơi))+$");
    public static final Pattern NEG=Pattern.compile(
        "(?iuU)\\b(?:khum|khôm|khum có|hok|hông|hổng|hem|hong|ko|khg|k0|chưa|chua|chưa hề|chưa có|không|khong|chẳng|đâu có|đâu đã|chả có|đừng|đừng có|khoan|hủy|huỷ|giả sử|giả dụ|lỡ như|có nên|định|tính sẽ|sắp|dự kiến|dự định|đang tính|mai sẽ)\\b");
    public static final Pattern MONEY=Pattern.compile("(?iuU)\\d[\\d.,]* *(?:k|tr\\d*k?|triệu|trieu|nghìn|ngàn|nghin|ngan|củ|đ|₫|đồng|vnd)\\b|\\b\\d{4,12}\\b");

    // hypothetical
    public static final Pattern KH_CHANG_CHUA_DUNG = 
            Pattern.compile("(?s).*\\b(?:k|kh|chang|chua|dung co|dinh mua|co nen|du kien|chac la|gia su|neu nhu|tinh mua|tinh an|sap mua|se mua|mai mua|du tinh|muon mua|muon tra|muon vay|muon chi|nghe noi|bao gia|du toan)\\b.*");
    public static final Pattern HA = Pattern.compile("(?iuU).*\\bhà[.!]*$");
    public static final Pattern DUNG_KHONG_KO_PHAI = 
            Pattern.compile(".*(?: dung khong| dung ko| phai ko| phai khong| ha| a khong| duoc khong| chua nhi| chua vay| chua a| chua| dung k| dung hong| that khong| hay sao| khong nhi)[.!?]*$");

    // expand
    public static final Pattern DAT_TAO_BAO_THUC = 
            Pattern.compile("(?iuU)^(?:(?:đặt|dat|tạo|tao) )?(?:báo thức|bao thuc|lời nhắc|loi nhac|lịch nhắc|lich nhac)(?: cho)? (?=.+\\d|\\d|mai |mỗi |hằng |hàng )");
    public static final Pattern GHI_LUU_CHU_NHO = 
            Pattern.compile("^(?:ghi:|luu |ghi chu|ghi nho|note:|hoc:|tim |ai:|nhac lai cho|mat khau|pass |doi ten vi).*");
    public static final Pattern ENDING_PUNCTUATION = Pattern.compile("[.!?]+$");
    public static final Pattern MAI_NGAY_HNAY_HOM = 
            Pattern.compile("^(mai|ngay mai|hnay|hom nay|t[2-7]) (\\d{1,2}[hg]\\d{0,2}) (?:nhac|nhak|nhacc|nhca) (?:t|toi|minh|tui) (.+)$");
    public static final Pattern WEEKDAY_SHORT = Pattern.compile("t[2-7]");
    public static final Pattern HOM_QUA_HQUA_HQA = Pattern.compile("^(?:hom qua|hqua|hqa) (?:quen ghi|quen luu) (\\d+(?:k|tr|d)) (.+)$");
    public static final Pattern THU_NO_TRA_VAY = Pattern.compile(".*\\b(?:thu|no|tra|vay|muon|luong|chuyen|nhan|cho)\\b.*");
    public static final Pattern VUA_MOI_AN_SANG = 
            Pattern.compile("^(?:vua |moi )?(an sang|an trua|an toi) (?:het )?(\\d+k) (?:vs|voi|va) (?:cf|cafe|ca phe) (\\d+)(k?)$");
    public static final Pattern NHAC_HEN_GIO_GHI = Pattern.compile(".*\\b(?:nhac|hen gio|ghi chu|luu|tim|lich|doi ten|tieu de)\\b.*");
    public static final Pattern OKE_OKIE_OKI_OKELA = Pattern.compile("(?:oke|okie|oki|okela|chot|chot di|chot luon|luu di|luu luon|dung roi)");
    public static final Pattern THOI_BO_KHOI_DI = 
            Pattern.compile("thoi bo|thoi khoi|bo di|huy di|thoi dung|khoi luu|thoi khong luu|dung ghi|huy bo|bo qua di");
    public static final Pattern THE_VAY_CON_HO = 
            Pattern.compile("(?:the |vay )?(?:con )?(?:ho[mn] qua|hqua|h qua|hqa|hom wa|bua qua)(?: thi sao| sao| nua)?");
    public static final Pattern THE_VAY_CON_HNAY = Pattern.compile("(?:the |vay )?(?:con )?(?:hnay|homnay|bua nay)(?: thi sao| sao)?");
    public static final Pattern THE_VAY_CON_THANG = 
            Pattern.compile("(?:the |vay )?(?:con )?(?:thang roi|thang vua roi|thang trc|thang truoc)(?: thi sao| sao)?");
    public static final Pattern THE_VAY_CON_TUAN = Pattern.compile("(?:the |vay )?(?:con )?(?:tuan roi|tuan trc|tuan truoc)(?: thi sao| sao)?");
    public static final Pattern THE_VAY_CON_BAO = 
            Pattern.compile("(?:the |vay )?(?:con )?(?:bao nhieu|bn|bnh|bnhiu|bao nhieu nua|bao nhieu vay|bao nhiu|may dong|lai bn|lai bao nhieu)");
    public static final Pattern MINH_TUI_TOI_EM = 
            Pattern.compile("(?:(?:minh|tui|toi|t|em|to) )?(?:dang |con )?no (?:nhung )?ai(?: vay| nhi| bao nhieu| bn| may tien| het bao nhieu| z)?");
    public static final Pattern CON_NHUNG_AI_DANG = 
            Pattern.compile("(?:con |nhung )?ai (?:dang |con )?no (?:minh|tui|toi|t|em|to)(?: vay| nhi| bao nhieu| bn| z)?");
    public static final Pattern XEM_KIEM_TRA_CAC = 
            Pattern.compile("(?:xem |kiem tra )?(?:cac vi|so du cac vi|vi cua toi|vi cua minh|tien trong cac vi|co nhung vi nao)");
    public static final Pattern HOAN_TAC_BO_HUY = 
            Pattern.compile("(?:hoan tac|bo|huy) (?:lan |khoan )?(?:ung ho|chia tien|chia hoa don|hoa don chung)(?: vua roi| hoi nay| luc nay| gan nhat)?");
    public static final Pattern NHAC_HEN_GIO_DAT = Pattern.compile(".*\\b(?:nhac|hen gio|dat lich|remind)\\b.*");
    public static final Pattern DUNG_KHONG_HOK_KHUM = Pattern.compile("^(?:dung|khong|hok|khum|khoan|ko|hem|hong) .*");
    public static final Pattern PHUT_PH_SAU = Pattern.compile("(?iuU)\\b(\\d{1,3}) *(?:phút|phut|p|ph) sau\\b");
    public static final Pattern NUA_TIENG_SAU = Pattern.compile("(?iuU)\\b(?:nửa tiếng nữa|30p sau)\\b");
    public static final Pattern BUA_MOT_NGAY = Pattern.compile("(?iuU)\\b(?:bữa mốt|ngày mốt|ngay mot)\\b");
    public static final Pattern NHAC_GIUM_DUM_GIUP = 
            Pattern.compile("(?iuU)^(?:nhắc|nhac) (?:giùm|dùm|giúp|hộ|gium|dum) (?:mình|tui|tôi|toi|tớ|em|t) ");
    public static final Pattern NHO_NHAC = Pattern.compile("(?iuU)^(?:nhớ nhắc|nho nhac) ");
    public static final Pattern NHO_NHAC_MINH_TUI = 
            Pattern.compile("(?iuU)^(?:nhớ |nho )?(?:nhắc|nhac) (?:mình|tui|tớ|toi|tôi|em|t)(?: giùm| dùm| với| nha) ");
    public static final Pattern BAO_NHIEU_NHIU_BN = 
            Pattern.compile(".*\\b(?:bao nhieu|bao nhiu|bn|bnh|bnhiu|het may tien|may dong|may tien|het nhieu|nhieu tien|tong cong)\\b.*");
    public static final Pattern HQUA_QUA_HOM_WA = Pattern.compile(".*\\b(hqua|h qua|hom qua|hom wa|hqa|bua qua)\\b.*");
    public static final Pattern THANG_ROI_TRC_TRUOC = Pattern.compile(".*\\b(thang roi|thang trc|thang truoc)\\b.*");
    public static final Pattern HNAY_HOMNAY_NAY_BUA = Pattern.compile(".*\\b(hnay|homnay|nay|bua nay)\\b.*");
    public static final Pattern CHUYEN_VI_NGAN_SACH = 
            Pattern.compile(".*\\b(?:chuyen|vi|ngan sach|han muc|no|nhac|an sang|an trua|an toi|thu chi|con lai|tat ca|chi tiet|lich su|so voi)\\b.*");
    public static final Pattern AN_UONG_TIEN_COM = Pattern.compile(".*\\b(?:an uong|tien an|tien com)\\b.*");
    public static final Pattern DI_LAI_LUU_TRU = Pattern.compile(".*\\b(?:di lai|luu tru|sinh hoat|mua sam)\\b.*");
    public static final Pattern HQUA_HQA_QUA = Pattern.compile("(?iuU)\\b(?:hqua|hqa|h qua)\\b");
    public static final Pattern HNAY_HOMNAY = Pattern.compile("(?iuU)\\b(?:hnay|homnay)\\b");
    public static final Pattern TIEU_CHI_XAI_TON = Pattern.compile(".*\\b(?:tieu|chi|xai|ton|tieu het|dot het)\\b.*");
    public static final Pattern THU_KIEM_DUOC_NHAN = Pattern.compile(".*\\b(?:thu|kiem duoc|nhan duoc|tien vao)\\b.*");
    public static final Pattern DO_XAG_XG = Pattern.compile("(?iuU)\\bđổ (?:xăg|xg)\\b");
    public static final Pattern TR_CU_NGHIN_NGAN = Pattern.compile("(?iuU)(\\d(?:k|tr|đ|củ|nghìn|ngàn)) (?:rồi|rùi|r|xong|xong rồi|rồi đó|ròi)$");
    public static final Pattern DO_XAG_XG_XA = Pattern.compile("(?iuU)^(?:đổ xăg|đổ xg|đổ xă ng|đổ xăng xe) ");
    public static final Pattern GRAB_BIKE_GRABBIKE_XE = Pattern.compile("(?iuU)^(?:grab bike|grabbike|xe công nghệ|xe ôm công nghệ) ");
    public static final Pattern CAFE_CA_PHE_FE = Pattern.compile("(?iuU)^(?:cafe|cà phê|cà fê|cà fe|cf|cfe|càfé) ");
    public static final Pattern COM_TRUA_NAY = Pattern.compile("(?iuU)^(?:cơm trưa|cơm trưa nay) ");
    public static final Pattern LUONG_DA_VE_ROI = 
            Pattern.compile("(?iuU)^(?:lương đã về|lương về rồi|đã nhận lương|vừa lĩnh lương|mới nhận lương|thực lãnh|lãnh lương) ");
    public static final Pattern TOI_TUI_MINH_EM = Pattern.compile("(?iuU)^(?:tôi |tui |mình |em |t )?(?:vừa |đã |mới )?trả dùm ");
    public static final Pattern TOI_TUI_MINH_EM_2 = Pattern.compile("(?iuU)^(?:tôi |tui |mình |em |t )?(?:vừa |đã |mới )?ứng giùm ");
    public static final Pattern TUI_MINH_TO_TOI = 
            Pattern.compile("(?iuU)^(?:tui |mình |tớ |tôi |t |em )?(?:xài|tiêu mất|hết mất|mất toi|đã xài|vừa xài|xai) ");
    public static final Pattern HNAY_HOMNAY_BUA_NAY = Pattern.compile("(?iuU)^(?:hnay|homnay|bữa nay) ");
    public static final Pattern HQUA_QUA_HOM_WA_2 = Pattern.compile("(?iuU)^(?:hqua|h qua|hom wa|hqa|hôm wa|bữa qua) ");
    public static final Pattern TUI_MINH_TO_TOI_2 = 
            Pattern.compile("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:ghi giúp|ghi dùm|ghi hộ|ghi giùm) (?:mình |tôi |tui |t )?(?:khoản )?(chi|thu) ");
    public static final Pattern TUI_MINH_TO_TOI_3 = 
            Pattern.compile("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:trót |lỡ )?(?:ghi nhầm|gõ nhầm|nhầm rồi|sai rồi|à nhầm|nham roi|a nham)[, ]+(?:là |phải là |chỉ )?");
    public static final Pattern TUI_MINH_TO_TOI_4 = 
            Pattern.compile("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:đang còn|vẫn còn|vẫn|đang|còn|dang con|van con) (?:nợ|no) ");
    public static final Pattern TUI_MINH_TO_TOI_5 = 
            Pattern.compile("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:vừa mới|mới vừa|vừa|mới|đã|vua|moi|da) (?:trả cho|trả lại cho|tra cho|thanh toán nợ|trả nợ cho) ");
    public static final Pattern TUI_MINH_MOI_TO = 
            Pattern.compile("(?iuU)^(?:tui|mình|mình mới|tớ|tôi|toi|t|em) (?:vừa |mới |đã )?(?:ck|chuyển khoản) trả ");
    public static final Pattern TUI_MINH_TOI_EM = Pattern.compile("(?iuU)^(?:tui |mình |tôi |t |em )?(?:trả|tra) .+");
    public static final Pattern ROI_RUI_XONG_DO = Pattern.compile("(?iuU).* (?:rồi|rùi|r|xong|xong rồi|rồi đó|ròi)$");
    public static final Pattern TUI_MINH_TOI_EM_2 = Pattern.compile("(?iuU)^(?:tui |mình |tôi |t |em )?(?:trả|tra) ");

    private NaturalVietnamesePatterns() {
    }
}
