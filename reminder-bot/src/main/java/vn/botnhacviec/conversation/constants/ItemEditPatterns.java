package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ItemEditService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ItemEditPatterns {

    public static final Pattern EDIT = Pattern.compile(
            "^(?:sua(?: lai)?|chinh(?: sua)?(?: lai)?|doi(?: lai| gio| lich)?|cap nhat(?: lai)?|edit)"
            + "(?:\\s+(?:ghi chu|thong tin|lich nhac|loi nhac|cai|muc|anh)(?: (?:do|nay|vua roi|vua luu|vua tao))?)?"
            + "(?:\\s+(?:giup|ho|cho)(?: (?:toi|minh|t|em))?)?"
            + "(?:\\s*#(\\d{1,18}))?"
            + "(?:\\s+(?:thanh|sang|la|bang))?(?:\\s*[:=,]\\s*|\\s+|$)");
    public static final Pattern VALUE = Pattern.compile("^(?:thanh|sang|la|dung la|phai la)\\s+");
    public static final Pattern CLOCK = Pattern.compile("\\d{1,2}(?:(?:h|g| gio)(?:\\s*\\d{1,2})?|:\\d{2})(?: (?:sang|chieu|toi|dem|trua))?");
    public static final Pattern POSITION = Pattern.compile(
            "^(?:(xoa|sua|doi|chinh sua)(?: lai)? )?(?:(?:cai|muc|dong|ghi chu) )?"
            + "(dau tien|dau|cuoi cung|cuoi|(?:thu |so )(?:nhat|hai|ba|tu|bon|nam|sau|bay|tam|chin|muoi|\\d{1,3}))"
            + "(?: di| (?:thanh|sang|la) (.+))?$");
    public static final Pattern SHIFT = Pattern.compile(
            "^(?:thoi )?(?:doi|chuyen|doi lich|lui|dich|doi gio|doi lai|doi cai do) (?:sang|qua|thanh) (sang|chieu|toi) (?:t|thu )([2-7])(?: di)?$");
    public static final Pattern CANCEL = Pattern.compile(
            "^(?:thoi |a |thoi thoi )?(?:huy(?: bo| sua| xoa| thao tac| yeu cau)?|giu (?:lai|nguyen|nhu cu)|"
            + "(?:dung|khoan|khoi|khong|ko|k|chua) (?:co )?(?:sua|xoa|doi|chinh sua)(?: nua| dau| voi)?|bo qua|de nguyen)(?: di| nhe| nha| da)?$");
    public static final Pattern DELETE = Pattern.compile(
            "^(?:xoa|delete)(?: (?:ho|giup)(?: toi| minh| t)?)?"
            + "(?: (?:cai|muc|ghi chu|anh|thong tin|lich nhac|lich|loi nhac))?"
            + "(?: (?:nay|do|ay|vua roi|vua luu|vua tao|vua them|moi luu|moi tao|vua gui|vua sua))?"
            + "(?: #(\\d{1,18}))?(?: di)?(?: nhe| nha| dum| giup minh| giup toi)?$");

    // handle
    public static final Pattern HANDLE_PATTERN = Pattern.compile("[.!]+$");
    public static final Pattern SUA_DOI_LAI_CAI = 
            Pattern.compile("(?:sua|doi)(?: lai)? (?:cai|khoan|giao dich) (?:vua roi|vua ghi|hoi nay|luc nay) (?:thanh|sang) \\d+(?:k|tr|d)");
    public static final Pattern CAI_MUC_VUA_ROI = Pattern.compile("(?:cai|muc) (?:vua roi|luc nay) huy(?: di)?");
    public static final Pattern SUA_DOI_CHINH_XOA = 
            Pattern.compile("^(?:sua|doi|chinh|xoa|cap nhat)\\b.*(?:\\?| duoc khong| duoc ko| duoc k| khong nhi| hay khong)$");
    public static final Pattern NEU_GIA_SU_HAY = 
            Pattern.compile("^(?:neu |gia su |hay la |co nen |hinh nhu |dung |khoan |chua |khong |ko |k |thoi |khoi ).*");
    public static final Pattern THANH_LA_SANG_SUA = Pattern.compile("^(?:thanh|la|sang|sua|doi|chinh|cap nhat) .*");
    public static final Pattern AN_SANG_TRUA_TOI = Pattern.compile("^(?:an sang|an trua|an toi|chi|thu|mua|ca phe|cf|tra no|tien xang) .*\\d.*");
    public static final Pattern TONG_CHI_THU_TIET = 
            Pattern.compile("^(?:tong chi|thu chi|chi tiet thu chi|xem lich|tao lich|nhac toi|xem ghi chu)\\b.*");
    public static final Pattern OK_CO_DONG_XAC = Pattern.compile("^(?:ok|co|dong y|xac nhan|yes|uh|u|sao|gi|xoa het|xoa tat ca)$");
    public static final Pattern SUA_DOI_XOA_CHINH = Pattern.compile("^(?:sua|doi|xoa|chinh sua) (?:het|tat ca|ca hai|ca 2|toan bo)(?: .*|$)");
    public static final Pattern SUA_DOI_CHINH_XOA_2 = Pattern.compile("^(?:sua|doi|chinh sua|xoa) (?:cai|muc|ghi chu|dong) (?:thu |so )?\\d{1,4}.*");
    public static final Pattern CAI_MUC_LICH_GHI = 
            Pattern.compile("(?:cai|muc|lich|ghi chu) (?:vua roi|vua tao|vua luu|luc nay|hoi nay|do|nay) (?:huy|xoa)(?: di)?"
                    + "|(?:huy|xoa|bo) (?:cai|muc|lich|ghi chu) (?:vua roi|luc nay|hoi nay|do|nay)(?: di)?");
    public static final Pattern SUA_DOI_CHINH_LAI = Pattern.compile("(?:sua|doi|chinh sua)(?: lai)? (?:ghi chu|lich|lich nhac|loi nhac)(?: .*|$)");
    public static final Pattern XOA_KHOAN_SUA_GIAO = Pattern.compile("^(?:xoa khoan|sua khoan|xoa giao dich|xac nhan xoa khoan)\\b.*");
    public static final Pattern TR_NGHIN_TRIEU = Pattern.compile(".*(?:k|tr|nghin|trieu|d|₫)$");
    public static final Pattern SUA_DOI_LAI_THANH = Pattern.compile("(?:sua|doi)(?: lai)? (?:thanh |khoan thu ).*\\d.*");
    public static final Pattern RIENG_MAI_HOM_NAY = Pattern.compile("rieng (?:mai|hom nay) .+");
    public static final Pattern HUY_XOA_KHONG_KO = Pattern.compile("huy|huy xoa|khong|ko|k|khong xoa|dung xoa|thoi|bo qua|giu nguyen|cancel");
    public static final Pattern HANDLE_PATTERN_2 = Pattern.compile("#?\\d{1,18}");
    public static final Pattern OK_CO_DONG_XAC_2 = Pattern.compile("ok|co|dong y|xac nhan|yes|uh|u");
    public static final Pattern GHI_CHU_ANH_THONG = Pattern.compile(".*\\b(?:ghi chu|anh|thong tin)\\b.*");
    public static final Pattern LICH_LOI_NHAC = Pattern.compile(".*\\b(?:lich|loi nhac)\\b.*");
    public static final Pattern HUY_SUA_BO_QUA = Pattern.compile("(?:huy|huy sua|bo qua|thoi|khong sua nua|giu nguyen|cancel)[.!]*");
    public static final Pattern SUA_DOI_CHINH = Pattern.compile("^(?:sữa|đợi|đói|đội|chính)\\b.*");
    public static final Pattern SUA_DOI_CHINH_CAP = Pattern.compile("sua|doi|chinh|cap nhat");
    public static final Pattern HANDLE_PATTERN_3 = Pattern.compile("#\\d{1,18}");
    public static final Pattern SUA_CHINH_DOI_CAP = Pattern.compile("^(?:sua|chinh sua|doi|cap nhat|edit)(?: lai| thanh| sang| ghi chu| #|$).*");
    public static final Pattern NGMAI_MAI_HOM_NAY = Pattern.compile(".*\\b(?:ngmai|mai|hom nay|hnay|ngay kia|thu [2-7]|\\d+[hg]\\d*|\\d+p nx)\\b.*");

    public static final Pattern MOVE_TO = Pattern.compile("(?iu)(?<!\\p{L})sang(?=\\s+(?:thứ|ngày|tuần|chủ|cn|mai|mốt|\\d))");

    private ItemEditPatterns() {
    }
}
