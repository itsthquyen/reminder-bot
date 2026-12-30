package vn.botnhacviec.autoledger.constants;

import java.util.regex.Pattern;

/** Mẫu câu về các khoản bot tự ghi, viết trên câu đã bỏ dấu. */
public final class AutoLedgerPatterns {

    public static final Pattern SHOW = Pattern.compile("^(?:cho )?(?:xem )?(?:cac |nhung )?khoan (?:bot |ban )?(?:da |vua )?tu (?:dong )?ghi(?: hom nay| gan day)?$"
            + "|^(?:xem )?bang tu (?:dong )?ghi$|^(?:bot |ban )?(?:da )?tu (?:dong )?ghi (?:duoc )?(?:nhung |may )?(?:gi|khoan nao|khoan)(?: roi| hom nay)?$");
    /** “2 là ăn uống”, “khoản 2 sang đi lại”. */
    public static final Pattern RENAME = Pattern.compile("^(?:khoan |so )?(\\d{1,2}) (?:la|sang|chuyen sang|chuyen thanh|doi sang|vao|xep vao) (?:nhom )?(.+)$");
    public static final Pattern REMOVE = Pattern.compile("^(?:bo|xoa|huy) (?:khoan |so )?(\\d{1,2})(?: di| nhe)?$");
    public static final Pattern ALL_FINE = Pattern.compile("^(?:dung|chuan|ok|oke|on|duoc)(?: (?:het|ca|roi|tat ca|luon|day))*$");
    public static final Pattern PRESSED = Pattern.compile("([ncsdtmkbo])(\\d{1,18})(?::(\\d{1,2}))?");
    /** Chữ hay có trong mọi nội dung chuyển khoản nên không nói lên hai khoản là một. */
    public static final Pattern COMMON_WORDS = Pattern.compile("\\b(?:tien|thang|chuyen|khoan|thanh|toan|dong|phi|hoa|don|tra|nop|cho|cua|den|tu|ngay|hang|moi|ngan|bank|vnd"
            + "|nguyen|tran|pham|hoang|van|thi|minh)\\b");
    /** Nội dung ngân hàng tự điền, giống nhau cho mọi người nhận nên không dùng để nhớ nhóm chi. */
    public static final Pattern GENERIC_TRANSFER = Pattern.compile("\\b(?:chuyen (?:tien|khoan)|ck|giao dich)\\b");
    public static final Pattern NOT_WORDS = Pattern.compile("[^a-z0-9]+");

    private AutoLedgerPatterns() {
    }
}
