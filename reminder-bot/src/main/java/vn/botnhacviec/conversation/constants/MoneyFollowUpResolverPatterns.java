package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu MoneyFollowUpResolver dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MoneyFollowUpResolverPatterns {

    public static final Pattern YES_WORD = Pattern.compile("(?:.*\\b)?(?:luu|ghi|dung|chuan|chot|duyet|yes|dr|okla|ok|oke|okie|oki|xac nhan|dong y|vang|da|u|uh|um)\\b.*");
    public static final Pattern NO_WORD = Pattern.compile(".*\\b(?:khong|ko|k|dung (?:luu|ghi)|khoi|thoi|huy|bo|sai|chua)\\b.*");

    // draft
    public static final Pattern AMOUNT = Pattern.compile(EverydayTextPatterns.AMT);
    public static final Pattern THEM_QUEN_CON_NUA = Pattern.compile("(?:^|.* )(?:them|quen|con|nua|ca|cong)(?: .*|$)");
    public static final Pattern LABEL_THEN_NUMBER = Pattern.compile("^(.+?) (\\d{1,3})(?: .*)?$");
    public static final Pattern BO_XOA_KHONG_CO = Pattern.compile(".*\\b(?:bo|xoa|khong co|khoi|tru)\\b.+");
    public static final Pattern BO_XOA_KHONG_CO_2 = Pattern.compile(FollowUpTextPatterns.F + "\\b(?:bỏ|xóa|xoá|không có|khỏi|trừ|bo|xoa|khong co|ra|đi)\\b");

    // row
    public static final Pattern DONG_CAI_KHOAN_MON = 
            Pattern.compile("\\b(?:dong|cai|khoan|mon|so)(?: thu| so)? (\\d|dau tien|dau|nhat|hai|ba|bon|cuoi)\\b");

    // pendingMoney
    public static final Pattern NHAM_THOI_KHONG_KO = 
            Pattern.compile("(?:nham[, ]+)?(?:thoi|khong|ko|k|khoan|khoan da|huy|dung)(?:[, ]+(?:xoa|giu lai|giu nguyen|de do|di|da|dung xoa|de lai|bo|cu de))*|(?:nham[, ]+)?(?:dung|khong|khoi) xoa(?: nua)?|giu lai(?: di)?|de do(?: di)?|thoi de do");
    public static final Pattern UH_OK_OKE_OKIE = 
            Pattern.compile("(?:(?:u|uh|ok|oke|okie|dung roi|chac chan|dong y|vang|co|yes)[, ]*)*(?:xoa|bo|huy)(?: di| luon| luon di| no di| giup minh)*|chac chan(?: roi)?|(?:u|uh|ok|oke|okie|vang|yes|dung roi|dong y|co|xac nhan)");
    public static final Pattern MINH_TOI_LA_KHOAN = 
            Pattern.compile("(?:(?:minh|toi|la|khoan) )*(?:chi|tien ra|tra|tra cho ho|chi ra|minh tra|dua ho)(?: do| ra| nhe| nha| di| thoi)*");
    public static final Pattern MINH_TOI_LA_KHOAN_2 = 
            Pattern.compile("(?:(?:minh|toi|la|khoan) )*(?:thu|tien vao|nhan|nhan duoc|duoc nhan|ho dua(?: minh)?|thu vao)(?: do| vao| nhe| nha| di| thoi)*");
    public static final Pattern LA_NGHIN_NGAN_KA = Pattern.compile("(?:la )?(?:k|nghin|ngan|ka|canh)(?: nhe| nha| dong| do| chu)*");
    public static final Pattern LA_NGHIN_NGAN_TR = Pattern.compile("^(?:la |a )?(\\d[\\d.,]* ?(?:k|nghin|ngan|tr|trieu|d|dong))(?: nhe| nha| chu)*$");

    // rfNamed
    public static final Pattern KHOAN_TIEN_BUA = Pattern.compile(".*\\b(?:khoan|tien|bua)\\b.*");

    // money
    public static final Pattern NHAC_NEU_GIA_SU = Pattern.compile(".*\\b(?:nhac|neu|gia su|ngan sach|vi|muon)\\b.*");
    public static final Pattern VAY_MUON = Pattern.compile("(?U).*\\b(?:vay|mượn)\\b.*");
    public static final Pattern VAY_LA_BAO_NHIEU = Pattern.compile("vay (?:la )?.*(?:bao nhieu|nhieu|tong).*");
    public static final Pattern QUEN_SUA_CAP_NHAT = Pattern.compile(".*\\b(?:quen|sua|cap nhat|chinh)\\b.*");
    public static final Pattern KHOAN_CAI_MON_SUA = 
            Pattern.compile("^(?:khoan|cai|mon) (\\S+) (?:sua|doi|chuyen)?(?: lai)? ?(?:thanh|sang|la) (\\S+)(?: .*)?$");
    public static final Pattern GIAM_BOT_TRU = Pattern.compile(".*\\b(?:giam|bot|tru)\\b.*");
    public static final Pattern CON_XUONG_THANH_LA = Pattern.compile(".*\\b(?:con|xuong|thanh|la)\\b.*");
    public static final Pattern DO_NAY_KIA_LA = Pattern.compile("^" + EverydayTextPatterns.AMT + " (?:do |nay |kia )?la (\\p{L}.+)$");
    public static final Pattern SUA_DOI_CHINH_CAP = Pattern.compile("(?:sua|doi|chinh|cap nhat) .*");
    public static final Pattern KHOAN_CAI_MON_TRUOC = Pattern.compile(".*\\b(?:khoan|cai|mon) (?:truoc|dau|dau tien|kia|thu \\S+)\\b.*");
    public static final Pattern KHOAN_MON = Pattern.compile(".*\\b(?:khoan|mon)\\b.*");
    public static final Pattern THEM_CONG = Pattern.compile(".*\\b(?:them|cong)\\b.*");
    public static final Pattern THEM_CONG_VAO_CHO = Pattern.compile(".*\\b(?:them|cong)\\b.*\\b(?:vao|cho) (?:khoan|cai|hoa don|do|mon)\\b.*");
    public static final Pattern BUA = Pattern.compile("^bua ");
    public static final Pattern SUA = Pattern.compile("sua .*");
    public static final Pattern THANH_LAI_KHOAN_CAI = Pattern.compile(".*\\b(?:thanh|lai|khoan|cai|mon|tien|con|la)\\b.*");
    public static final Pattern THEM_CONG_NUA = Pattern.compile(".*\\b(?:them|cong|nua)\\b.*");
    public static final Pattern LA_KHOAN_CAI_MON = Pattern.compile(".*\\b(?:la|khoan|cai|mon)\\b.*");
    public static final Pattern THOI = Pattern.compile(".*\\b(?:thoi|a)$");
    public static final Pattern QUEN_CON_CA_VA = Pattern.compile("^(?:a )?(?:quen|con|ca|va|voi)\\b.*");
    public static final Pattern HO_NGUOI_TA_BAN = Pattern.compile(".*\\b(?:ho|nguoi ta|ban|bao|noi|khac|kia)\\b.*");
    public static final Pattern AROUND_NUMBER = Pattern.compile("^(.*?)\\b(\\d{1,3})\\b(.*)$");
    public static final Pattern HOM_QUA_HQUA_WA = 
            Pattern.compile("(hom qua|hqua|hom wa|h\\.qua|toi qua|hom kia|bua qua|(?:ngay )?\\d{1,2}/\\d{1,2}|ngay \\d{1,2})");
    /** So với một ngày khác, không phải nói khoản này là của ngày đó. */
    public static final Pattern SAME_AS_A_DAY = Pattern.compile("(?!.*\\bhinh nhu\\b)(?:.* )?(?:nhu|giong|y nhu|y het|y chang|lap lai|chep lai|copy lai)"
            + "(?: (?:nhu|het|y|cua|luc|ngay|khoan|cac khoan|may khoan))* (?:hom qua|hqua|hom wa|hom kia|bua qua).*");
    public static final Pattern CON_THE_VAY_VA = Pattern.compile("(?:con|the|vay|va)\\b.*");
    public static final Pattern CON_THE_VAY_THI = Pattern.compile("(?:con|the|vay) .*|.*\\b(?:thi sao|sao)$");
    public static final Pattern CA_HAI_2_BA = Pattern.compile(".*\\b(?:ca hai|ca 2|ca ba|ca \\d|tat ca|het)\\b.*");
    public static final Pattern CA_HAI_BA_BON = Pattern.compile(FollowUpTextPatterns.F + "\\bcả (?:hai|ba|bốn|\\d)\\b|\\btất cả\\b");
    public static final Pattern NGAY = Pattern.compile("^ngay ");
    public static final Pattern HQUA_HOM_WA_QUA = Pattern.compile("^(?:hqua|hom wa|h\\.qua|toi qua|bua qua)$");
    public static final Pattern DAY_NUMBER = Pattern.compile("\\d{1,2}");
    public static final Pattern XOA_BO_HUY_GO = Pattern.compile(".*\\b(?:xoa|bo|huy|go|khong tinh|thua|undo|hoan tac)\\b.*");
    public static final Pattern HAS_DIGIT = Pattern.compile(".*\\d.*");
    public static final Pattern KHOAN_CAI_MON_TRUOC_2 = Pattern.compile(".*\\b(?:khoan|cai|mon) (?:truoc|kia)\\b.*");
    public static final Pattern KHOAN_MON_TIEN = Pattern.compile(".*\\b(?:khoan|mon|tien)\\b.*");
    public static final Pattern CAI_KHOAN_NAY_DO = 
            Pattern.compile("(?:cai|khoan)(?: nay| do)? (?:la |ghi )?(?:khoan |tien )?thu(?: nhap| vao)?(?: ma| chu| co| day)*|(?:minh )?nhan duoc(?: ma| chu| day)*");
    public static final Pattern MINH_NHAN_DUOC_THU = Pattern.compile("(?:minh )?(?:nhan duoc|thu) (?:chu )?khong phai (?:la )?chi.*");
    public static final Pattern DOI_SUA_GHI_DAT = 
            Pattern.compile("^(?:(?:doi|sua|ghi|dat)(?: lai)? )?(?:(?:noi dung|ten|tieu de)(?: lai)?(?: thanh| la| sang)|(?<=ghi |lai )la) (.+?)(?: nhe| nha| di)*$");
    public static final Pattern THEM_GHI_CHU_LA = Pattern.compile("^(?:them )?ghi chu(?: them)?(?: la|:)? (?:la )?(.+?)(?: nhe| nha)*$");
    public static final Pattern XEP_CHUYEN_CHO_PHAN = 
            Pattern.compile("^(?:(?:xep|chuyen|cho|phan loai|tinh|gan|dua)(?: no| khoan nay| cai nay)? ?(?:vao|sang|la)?(?: nhom| muc| loai)?|nhom|muc) (.+?)(?: nhe| nha| di)*$");
    public static final Pattern THEM_LAN_NUA_HET = Pattern.compile(".*\\b(?:them|lan nua|y het|y chang)\\b.*");
    public static final Pattern HAS_TWO_DIGITS = Pattern.compile(".*\\d{2,}.*");
    public static final Pattern THOI_THEM_LAI_DI = Pattern.compile("(?:thoi )?(?:them|lai)(?: di)?");
    public static final Pattern GHI_SAI_NHAM_LON = Pattern.compile("(?:ghi )?(?:sai|nham|lon)(?: roi| tien| so tien| mat| het| roi do)*");
    public static final Pattern THU_TRU_CHI_CON = Pattern.compile("thu tru chi (?:con |la |con lai )*(?:bao nhieu|nhieu|nhiu|bn).*");
    public static final Pattern TONG_CHI_TAT_CA = Pattern.compile("tong chi .*|.*\\b(?:tat ca|ca nhan|chuyen)\\b.*|con .*");
    public static final Pattern BAO_NHIEU_NHIU_BN = Pattern.compile(".*\\b(?:bao nhieu|nhieu|nhiu|bn|bnh|may|tong|bao nhiu)\\b.*");

    /** Lời nói lại số tiền của một khoản đã nêu tên. */
    /** “Khoản khách sạn là 850k chứ”, “sửa khoản khách sạn thành 850k”: chắc chắn là khoản cũ. */
    public static final Pattern THAT_ENTRY = Pattern.compile("(?:(?:sua|doi|chinh)(?: lai)? )?khoan (?!nay\\b|do\\b|moi\\b).+ (?:la|thanh) .*\\d.*");
    public static final Pattern RESTATED = Pattern.compile(".*\\b(?:thanh(?! toan)|la|dieu chinh|chinh|sua lai|doi lai|dung ra|thuc ra|that ra|nham|moi dung|moi phai)\\b.*");
    public static final Pattern NOT_BOUGHT = Pattern.compile(" (?:chua|khong|dau co|ghi nham|nham)\\b.*$");
    public static final Pattern BUYING = Pattern.compile("^mua (?=\\S+ \\S)");

    private MoneyFollowUpResolverPatterns() {
    }
}
