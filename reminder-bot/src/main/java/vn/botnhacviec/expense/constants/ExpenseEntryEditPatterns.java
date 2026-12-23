package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseEntryEditService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseEntryEditPatterns {

    public static final String STALE="Giao dịch đã đổi hoặc hết hạn. Hãy xem lại trước khi sửa.";
    public static final Pattern EDIT=Pattern.compile("^(?:(?:a )?nham,? |a |sua |doi |cong |)(.*?)(?:thanh |co |thuc nhan |la )?$");

    // combined
    public static final Pattern DONG_XAC_NHAN = Pattern.compile("dong y|xac nhan");
    public static final Pattern TONG_CONG_CHI_BAO = Pattern.compile("^(?:tong|tong cong|chi) (.+?) (?:bao gom|gom|trong do) (.+)$");
    public static final Pattern VA = Pattern.compile("(?iuU),\\s+|;\\s*|\\s+(?:và|va)\\s+");

    // changePart
    public static final Pattern GIU_TONG_DOI = Pattern.compile("giu tong|doi tong");
    public static final Pattern SUA_THANH = Pattern.compile("sua .+ thanh .+");

    // metadata
    public static final Pattern DONG_XAC_NHAN_OK = Pattern.compile("dong y|xac nhan|ok");
    public static final Pattern CHUYEN_GAN_DOI_SUA = 
            Pattern.compile("^(?:(?:chuyen|gan|doi|sua) )?(?:khoan|hoa don|giao dich) (?:nay|do|vua roi) (?:la |sang |vao |ve |thuoc |thanh |cho )?(.+)$");
    public static final Pattern NGAY_HOM_QUA_NAY = Pattern.compile("(?:ngay )?\\d{1,2}/\\d{1,2}(?:/\\d{4})?|hom (?:qua|nay|kia)");

    // handle
    public static final Pattern CON_LAI_LA_VE = 
            Pattern.compile("(?:con lai (?!la ).+|(?:ve xe|ve tau|khach san|may bay|an uong|taxi|an sang|an trua|an toi) \\d.*)");
    public static final Pattern HANDLE_PATTERN = Pattern.compile("[.!]+$");
    public static final Pattern DONG_XAC_NHAN_OK_2 = Pattern.compile("dong y|xac nhan|ok|co");
    public static final Pattern TOI_SHOP_DUOC_VUA = Pattern.compile("^(?:toi |shop |duoc |vua |da )*(?:hoan|hoan tien) .*");
    public static final Pattern SUA = Pattern.compile("(?iuU)^sữa .*");
    public static final Pattern NHAM_SUA_DOI_CONG = Pattern.compile("^(?:a |nham,? |sua |doi |cong |luong thuc nhan ).*\\d.*");
    public static final Pattern CO_THOI = Pattern.compile(".+ co \\d.* thoi");
    public static final Pattern SUA_DOI_KHOAN_THU = Pattern.compile("^(sua|doi) (khoan (?!thu (?:nhat|hai|ba|[1-9]) )|lich |ghi chu ).*");
    public static final Pattern KHONG_CHUA_NEU_MAI = Pattern.compile(".*\\b(khong|chua|neu|mai|se|nhac|bao nhieu|du tinh)\\b.*");
    public static final Pattern TIEN = Pattern.compile("^tien ");
    public static final Pattern TOI_SHOP_DUOC_VUA_2 = Pattern.compile("^(?:toi |shop |duoc |vua |da )*hoan(?: tien)?");
    public static final Pattern THOI_CO_VAO_HOA = Pattern.compile("|thoi|co|vao hoa don do|vao khoan do");
    public static final Pattern LAI_THANH_KHOAN_NAY = 
            Pattern.compile("lai|lai thanh|khoan nay|khoan do|cai do|hoa don do|thanh|la|co|sua|doi|cong|a|nham");
    public static final Pattern KHOAN_THU_NHAT_HAI = Pattern.compile("khoan thu (?:nhat|hai|ba|[1-9])");

    private ExpenseEntryEditPatterns() {
    }
}
