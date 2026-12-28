package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu MoneyPhraseTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MoneyPhraseTranslatorPatterns {

    public static final Pattern FILLER = Pattern.compile(EverydayTextPatterns.F + "(?:^|(?<=[ ,.]))(?:ờ+m?|ừm+|à ừ|ậm ừ|kiểu như|nói chung là)[, .]+");
    public static final Pattern CORRECTED = Pattern.compile(EverydayTextPatterns.F + "\\b\\d[\\d.,]* ?(?:nghìn|ngàn|k|triệu|tr|đồng|đ)?,? (?:à không|à nhầm|à quên|không phải|nhầm|ý (?:mình |tôi )?là)[, ]+(?=\\d[\\d.,]* ?(?:nghìn|ngàn|k|triệu|tr|đồng|đ))");
    public static final String PAST_DAY = "(hom qua|hom kia|bua qua|\\d{1,2}/\\d{1,2})";
    public static final Pattern MOVED = Pattern.compile("^(?:(?:cai|khoan|may cai|may khoan)(?: (?:nay|do|kia|vua roi))?(?: (?:la|cua))?|(?:chuyen|doi)(?: no| (?:khoan|cai)(?: (?:do|nay))?)?(?: (?:sang|qua|ve|thanh|vao))|la) (?:ngay )?"
            + PAST_DAY + "(?: co| chu| moi dung| ma)?$");
    public static final Pattern PAST_WEEKDAY = Pattern.compile(EverydayTextPatterns.F + "\\b(?:thứ ([2-7]|hai|ba|tư|năm|sáu|bảy)|t([2-7])|(chủ nhật|cn)) (?:vừa rồi|vừa qua|tuần trước|tuần rồi|hôm rồi)\\b");
    public static final Pattern PIECE = Pattern.compile("(.+?)[ :]" + EverydayTextPatterns.AMT + "(?:[ ,;+]+|$)");

    // heardAs
    public static final Pattern HEARD_AS_PATTERN = Pattern.compile("[.!]+$");
    public static final Pattern HEARD_AS_PATTERN_2 = Pattern.compile("[ \\t]+");

    // moneyEdits
    public static final Pattern BI_TRUNG_ROI_GHI = Pattern.compile("(?:bi )?trung(?: roi)?(?:[, ].*)?|(?:ghi )?nham(?: roi)?");
    public static final Pattern NHAC_BAO_NHIEU_NGAN = Pattern.compile(".*\\b(?:nhac|bao nhieu|ngan sach|han muc)\\b.*");
    public static final Pattern UA_NHAM_GHI_QUEN = 
            Pattern.compile("^(?:a |ua )?(?:nham|ghi nham|quen|khong phai)(?: roi)?[, ]+(?:la |phai la )?" + EverydayTextPatterns.AMT + "(?: co| moi dung| thoi| chu)?$");
    public static final Pattern SUA_DOI_LAI_KHOAN = 
            Pattern.compile("^(?:sua|doi)(?: lai)? (?:khoan |tien |cai )?(.+?) (?:thanh|la|con|xuong|len) " + EverydayTextPatterns.AMT + "$|^(?:khoan )?(.+?) (?:la|co|chi|het co) " + EverydayTextPatterns.AMT + "(?: thoi| co| chu| moi dung)?$");
    public static final Pattern XOA_BO_HUY_GIUP = Pattern.compile("^(?:xoa|bo|huy)(?: giup| di)? khoan (.+?)(?: di| giup minh)*$");
    public static final Pattern NAY_DO_KIA_VUA = 
            Pattern.compile("(?:nay|do|kia|vua roi|vua ghi|hoi nay|luc nay|(?:chi|thu)?\\s?#?\\d+.*|dau tien|cuoi.*|thu .*)(?: .*)?");
    public static final Pattern UA_OI_UH_THOI = 
            Pattern.compile("^(?:(?:a|ua|oi|uh|y|thoi) )*(?:(?:quen|nham|ghi nham|go nham|sai|sai roi|nham roi)[, ]+)?(?:khoan |tien |cai )?(\\p{L}.*?) (\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?) (?:moi dung|moi phai|co|chu|chu khong phai .+)$");
    public static final Pattern MONEY_EDITS_PATTERN = Pattern.compile("\\d{1,3}");
    public static final Pattern MONEY_EDITS_PATTERN_2 = Pattern.compile(".*\\D.*");
    public static final Pattern CHUYEN_DOI_CA_TAT = 
            Pattern.compile("^(?:(?:chuyen|doi) )?(?:ca|tat ca|het|toan bo)(?: (?:\\d{1,2}|hai|ba|bon|nam|may))?(?: (?:khoan|cai|mon))?(?: (?:do|nay|kia|vua roi))?(?: deu)? (?:la|sang|qua|ve|cua) (?:ngay )?" + PAST_DAY + "(?: co| chu| moi dung| ma)?$");
    public static final Pattern KHOAN_TIEN_CAI_LA = 
            Pattern.compile("^(?:khoan |tien |cai )?(\\p{L}.*?) (?:la|cua) (?:ngay )?" + PAST_DAY + "(?: co| chu| moi dung| ma)?$");
    public static final Pattern HOM_BUA_QUA_KIA = Pattern.compile(EverydayTextPatterns.F + ".*?((?:hôm|hom|bữa|bua) (?:qua|kia)|\\d{1,2}/\\d{1,2}).*");
    public static final Pattern SUA_DOI_LAI_THANH = Pattern.compile("(?:sua|doi)(?: lai)? (?:thanh )?\\d.*|a nham \\d.*");
    public static final Pattern UA_OI_UH_THOI_2 = 
            Pattern.compile("^(?:(?:a|ua|oi|uh|y|thoi) )*(?:(?:quen|nham|ghi nham|go nham|lon|ghi lon|sai|sai roi|nham roi|khong phai(?: \\S+){1,2}? ma(?: la)?|sua(?: lai)?(?: thanh)?|phai la|dung ra la|thuc ra(?: la)?|chinh lai(?: thanh)?)[, ]+)?"
                + "(?:la |thanh |con |co )?(\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?)(?: (?:moi dung|thoi|chu|co|moi phai|nha|chu khong phai .+))?$");
    public static final Pattern TR_TRIEU_NGHIN_NGAN = Pattern.compile("\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?");
    public static final Pattern THEM_CONG_VAO_CHO = 
            Pattern.compile("^(?:them|cong)(?: them)? " + EverydayTextPatterns.AMT + "(?: .+?)? (?:vao|cho) (?:khoan|cai|hoa don) (?:do|nay|kia|vua roi)$");
    public static final Pattern CAI_KHOAN_NAY_DO = 
            Pattern.compile("(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? )?(?:la )?(?:khoan |tien )?thu (?:chu )?(?:khong phai|khong phai la) (?:khoan |tien )?chi.*");
    public static final Pattern CAI_KHOAN_NAY_DO_2 = 
            Pattern.compile("(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? )?(?:la )?(?:khoan |tien )?chi (?:chu )?(?:khong phai|khong phai la) (?:khoan |tien )?thu.*");
    public static final Pattern CAI_KHOAN_NAY_DO_3 = 
            Pattern.compile("^(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? la|(?:xep|chuyen|doi)(?: no| khoan nay)? (?:vao|sang)(?: nhom| muc)?) (.+?)(?: (?:chu )?khong phai .+)?$");
    public static final Pattern DOI_SUA_TEN_NOI = 
            Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de)(?: khoan)?(?: (?:nay|do))? (?:thanh|sang|la) (.+)$");
    public static final Pattern UA_GHI_NHAM_ROI = 
            Pattern.compile("(?:(?:a |ua )?(?:ghi )?nham(?: roi)?[, ]+|thoi[, ]+|bi trung(?: roi)?[, ]+|trung roi[, ]+)?(?:xoa(?: bot)?(?: giup)?(?: mot| 1)?(?: (?:cai|khoan|giao dich))?|(?:bo|huy)(?: bot)?(?: giup)?(?: mot| 1)? (?:cai|khoan|giao dich))(?: (?:vua roi|vua ghi|nay|do|hoi nay|luc nay|di))*(?: giup minh| di)*|hoan tac|undo");

    // heard
    public static final Pattern HEARD_PATTERN = Pattern.compile(EverydayTextPatterns.AMT);
    public static final Pattern HEARD_PATTERN_2 = Pattern.compile("[^\\p{L}\\d ]");
    public static final Pattern DANG_DO_NAY_KIA = 
            Pattern.compile(EverydayTextPatterns.F + "\\b(?:đang|đó|này|kia|ấy|sale|còn|giá|giảm|xuống|lên|tới|chỉ|có|bán|nghe|nói|bảo|là|mới|vừa|tậu|mua|hết|tận)\\b");

    // bought
    public static final Pattern DUNG_ROI_THE_PHAI = 
            Pattern.compile("dung|dung roi|dung the|phai|phai roi|u|uh|um|ok|oke|okie|dong y|co|chuan|xac nhan");
    public static final Pattern KHONG_LA_CO_CHI = 
            Pattern.compile("^(?:khong[, ]+)?(?:la |co |chi |het |gia )*" + EverydayTextPatterns.AMT + "(?: thoi| co)?$");
    public static final Pattern CUNG_VUA_MOI_DA = 
            Pattern.compile("^" + EverydayTextPatterns.ME + "?(?:cung |vua |moi |da |lai )*(?:mua|lay|chot|tau|sam)(?: luon)? (?:cai |con |chiec |doi |bo )?(.+?)(?: (?:do|nay|kia|ay))?(?: luon)? roi$");
    public static final Pattern CAI_CON_CHIEC = Pattern.compile("cai|con|chiec");

    // money
    public static final Pattern NHAC_BAO_THUC_GHI = Pattern.compile(".*\\b(?:nhac|bao thuc|ghi chu|luu lai|dat lich)\\b.*");
    public static final Pattern TUAN_TRUOC_ROI = Pattern.compile(".*tuần (?:trước|rồi)");
    public static final Pattern DONG = Pattern.compile(EverydayTextPatterns.F + "(?<=\\d) đóng\\b");
    public static final Pattern NGAY_HOM_THANG_NGHIN = 
            Pattern.compile(EverydayTextPatterns.F + "\\b(?:ngày|hôm) (\\d{1,2})\\b(?! ?(?:/|-|tháng|k\\b|nghìn|ngàn|triệu|tr\\b|đồng|đ\\b|củ|lít|người|cái|lần|ly|km))");
    public static final Pattern MOI_THANG_HANG_NGAY = Pattern.compile(".*\\b(?:moi thang|hang thang|moi ngay|hoa don|muc tieu|no|vay|muon)\\b.*");
    public static final Pattern CUOI_TUAN_TRUOC_ROI = 
            Pattern.compile("(?U).*\\b(?:cuối tuần trước|cuối tuần rồi|cuối tuần vừa rồi|tuần trước|tuần rồi|hôm nọ|hôm trước|bữa trước|mấy hôm trước|mấy bữa trước|dạo trước|hồi trước|tháng trước|đầu tháng|đầu tuần)\\b.*");
    public static final Pattern NO_VAY_MUON_LUONG = Pattern.compile(".*\\b(?:no|vay|muon|luong|ngan sach|han muc)\\b.*");
    public static final Pattern CUOI_TUAN_TRUOC_ROI_2 = 
            Pattern.compile("(?iuU)\\b(?:cuối tuần trước|cuối tuần rồi|cuối tuần vừa rồi|tuần trước|tuần rồi|hôm nọ|hôm trước|bữa trước|mấy hôm trước|mấy bữa trước|dạo trước|hồi trước|tháng trước|đầu tháng|đầu tuần)\\b");
    public static final Pattern CANH_THOI_ROI = Pattern.compile("(?:^|.* )(\\d+ ?cành)(?: thôi| rồi)?$");
    public static final Pattern CA_PHE_CAFE_CF = 
            Pattern.compile("^(?:ca phe|cafe|cf|com|pho|bun|banh mi|tra sua|tra da|gui xe|rau|thit|do an) (?:.* )?\\d{2,3}$");
    public static final Pattern TR_TRIEU_NGHIN_THANG = 
            Pattern.compile(EverydayTextPatterns.F + "(\\d ?(?:k|tr\\d*|đ|triệu|nghìn))/(?:tháng|năm|quý|kỳ)(?=.*\\b(?:đã|rồi|xong|vừa)\\b)");
    public static final Pattern NO_HAN_ONG_BA = Pattern.compile("(?U)^(?:nó|hắn|ổng|bả) .*");
    public static final Pattern DONG_2 = Pattern.compile("(?<![\\d.,])([1-9]\\d{0,2}) ?(?:dong|d|₫)(?![\\p{L}\\d])");
    public static final Pattern THANG = Pattern.compile("^thang (\\d{1,2})\\b(?!/).*");
    public static final Pattern SUA_THANH_KHOAN_LAI = 
            Pattern.compile("^sua (?!.*\\bthanh\\b)(?!khoan\\b|lai\\b|dong\\b|cai\\b|so\\b|tien\\b|[#\\d])(.+?) (?:het )?" + EverydayTextPatterns.AMT + "$");
    public static final Pattern SINH_NHAT_DU_AN = Pattern.compile("^(?:sinh nhat|du an|thoi quen|tai lieu) .*\\b(?:het|ton|mat)\\b.*");

    // budgetsAndWallets
    public static final Pattern THANG_NAY_MOI_HANG = 
            Pattern.compile("^(?:(?:thang nay|moi thang|hang thang) )?(?:(?:cho phep|chi|chi duoc|chi cho phep|gioi han|canh bao(?: (?:minh|toi))?(?: khi| neu)?) )?(?:.*?)(?:toi da|khong qua|qua|vuot|vuot qua|gioi han|chi tieu|chi duoc tieu) " + EverydayTextPatterns.AMT + "(?: .*)?$");
    public static final Pattern TOI_DA_KHONG_QUA = Pattern.compile(".*\\b(?:toi da|khong qua|gioi han|canh bao|cho phep)\\b.*");
    public static final Pattern THANG_NAY_MOI_HANG_2 = 
            Pattern.compile("(?:thang nay|moi thang|hang thang) chi (?:duoc )?tieu " + EverydayTextPatterns.AMT + "(?: thoi| cho .*| .*)?");
    public static final Pattern DAT_HAN_MUC_NGAN = 
            Pattern.compile("^dat (?:han muc|ngan sach) (.+?) " + EverydayTextPatterns.AMT + " (?:mot|1|moi|hang) thang$");
    public static final Pattern NANG_TANG_GIAM_HA = 
            Pattern.compile("^(?:nang|tang|giam|ha|doi|sua)(?: no)?(?: len| xuong| thanh| con)+ " + EverydayTextPatterns.AMT + "$");
    public static final Pattern TAO_MO_THEM_VI = Pattern.compile("^((?:tao|mo|them) vi .+?) (?:co|voi|so du) " + EverydayTextPatterns.AMT + "$");
    public static final Pattern RUT_CHUYEN_NAP_TU = 
            Pattern.compile("^(?:rut|chuyen|nap) " + EverydayTextPatterns.AMT + " (?:tu )(?:vi )?(.+?) (?:ve|ra|sang|qua|vao|den|thanh) (?:vi )?(.+)$");

    // priced
    public static final Pattern MOI_CAI_CHIEC_VE = 
            Pattern.compile("^(.*?)\\b(\\d{1,3}) (.+?),? (?:moi (?:cai|chiec|ve|ly|hop|kg|can|phan|suat|goi|nguoi)|gia) " + EverydayTextPatterns.AMT + "$|^(.*?)\\b(\\d{1,3}) (.+?),? " + EverydayTextPatterns.AMT + " (?:mot|1|moi) (?:cai|chiec|ve|ly|hop|kg|can|phan|suat|goi|nguoi)$");

    // income
    public static final Pattern ME_BO_BA_CHA = 
            Pattern.compile("^(?:me|bo|ba|cha|ong|ba|chu|bac|co|anh|chi)(?: [a-z]+)? (?:cho|bieu|tang) " + EverydayTextPatterns.AMT + " .+$");
    public static final Pattern MUON_VAY = Pattern.compile(".*\\b(?:muon|vay)\\b.*");
    public static final Pattern VUA_MOI_DA_THU = Pattern.compile("^(?:vua |moi |da )?thu (?:duoc )?tien (.+?) " + EverydayTextPatterns.AMT + "$");
    public static final Pattern NO = Pattern.compile(".*\\bno\\b.*");
    public static final Pattern VUA_MOI_DA_THU_2 = Pattern.compile(EverydayTextPatterns.F + "^(?:vừa |mới |đã )?thu .*");
    public static final Pattern CONG_TY_SEP_BEN = 
            Pattern.compile("^(?:cong ty|sep|ben .+?) (?:vua |moi |da )?tra (?:tien )?(.+?) " + EverydayTextPatterns.AMT + "$");
    public static final Pattern DUOC_HOAN_TIEN = Pattern.compile("^(?:duoc )?hoan tien (.+?) " + EverydayTextPatterns.AMT + "$");

    // items
    public static final Pattern HET_GOM_BAO_TRONG = 
            Pattern.compile("^(.+?) (?:het )?" + EverydayTextPatterns.AMT + ",? (?:gom|bao gom|trong do)(?: co)? (.+)$");
    public static final Pattern GOM_TRONG_DO_BAO = 
            Pattern.compile(".*\\b(?:gom|trong do|bao gom|tong|con lai|tu .* den|chia|no|vay|muon|tra lai|giam|thieu|khoang|hoac|hay|neu|thue|tru|luong|thuong|thu|nhan|ung|rut|atm)\\b.*");
    public static final Pattern ITEMS_PATTERN = Pattern.compile(".*\\d.*");
    public static final Pattern VA_VOI_ROI_CONG = Pattern.compile(EverydayTextPatterns.F + "^(?:và|với|rồi|cộng|\\+|,)\\s*");
    public static final Pattern ITEMS_PATTERN_2 = Pattern.compile(".*\\p{L}{2,}.*");
    public static final Pattern HOM_QUA_KIA_NAY = 
            Pattern.compile(EverydayTextPatterns.F + "^(?:hôm qua|hôm kia|hôm nay|sáng|trưa|tối|chi|mua|ăn|uống|\\d{1,2}/).*");

    private MoneyPhraseTranslatorPatterns() {
    }

    /** Chuyển tiền ra khỏi một ví. {@code wallet} đã bỏ dấu. */
    public static Pattern moveOut(String wallet) {
        return Pattern.compile("^(?:vi )?" + Pattern.quote(wallet) + " (?:chuyen|rut) " + EverydayTextPatterns.AMT + " (?:qua|sang|ra|ve|vao) (?:vi )?(.+)$");
    }

    /** Khoản chi trả bằng một ví. {@code wallet} đã bỏ dấu. */
    public static Pattern paidWith(String wallet) {
        return Pattern.compile("^(.+) (?:bang|qua|tu|vao) " + Pattern.quote(wallet) + "$");
    }
}
