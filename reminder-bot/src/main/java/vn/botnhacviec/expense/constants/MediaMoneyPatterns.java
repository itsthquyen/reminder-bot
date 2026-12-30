package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu MediaMoney dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MediaMoneyPatterns {

    public static final String VALUE = "([0-9]{1,3}(?:[., ]\\d{3})+|\\d{4,12})\\s*(?:d|vnd|dong|₫)?$";
    public static final Pattern TOTAL = Pattern.compile(
            "^(tong cong|tong tien|thanh tien|can thanh toan|total|tong thanh toan|so tien(?: chuyen)?|gia tri giao dich)\\s*[:=]?\\s*" + VALUE);
    public static final Pattern PRODUCT = Pattern.compile("^(.{2,80}?)\\s+" + VALUE);

    // receipt
    public static final Pattern PRINTED_DAY = Pattern.compile("(?<!\\d)(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2})(?!\\d)");
    public static final Pattern SHOP = Pattern.compile("(?U)[\\p{L}][\\p{L} &'.-]{2,58}");
    public static final Pattern NOT_SHOP = Pattern.compile("\\b(?:hoa don|phieu|bill|receipt|invoice|ngay|dia chi|dc|so|ban|thu ngan|khach|tong|chuyen|xin|cam on|welcome)\\b");
    public static final Pattern HAS_LETTER = Pattern.compile(".*\\p{L}.*");
    public static final Pattern VAT_THUE_TONG_GIAM = 
            Pattern.compile(".*\\b(?:vat|thue|tong|giam|chiet khau|khach dua|tien thua|tien mat|thanh toan|ma gd|stk|tai khoan|hotline)\\b.*");

    // line
    public static final Pattern ENDING_STOPS = Pattern.compile("[.!]+$");
    public static final Pattern MINH_TOI_TUI_EM = 
            Pattern.compile("^(?:(?:minh|toi|tui|em|hom nay|hom qua|sang nay|trua nay|chieu nay|toi nay|toi qua|nay|vua|moi|da) )*(?:chi|thu|an|uong|ca phe|tra|mua|do|luong|thuong|tien|dong|nop|gui xe|taxi|grab|di|cat toc|sua|kham|bia|com|pho|bun|banh) .+");
    public static final Pattern SUA_LAI_XOA_HUY = 
            Pattern.compile(".*\\b(?:sua lai|xoa|huy|nhac|doi thanh|khong|chua|neu|vay|tra no|chuyen khoan|se|mai|dinh)\\b.*");

    private MediaMoneyPatterns() {
    }
}
