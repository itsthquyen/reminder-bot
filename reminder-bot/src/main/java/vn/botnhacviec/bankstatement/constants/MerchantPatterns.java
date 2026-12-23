package vn.botnhacviec.bankstatement.constants;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Nhận người bán trong nội dung chuyển khoản, viết trên câu đã bỏ dấu, chữ thường. */
public final class MerchantPatterns {

    /** Tên hay gặp và nhóm chi gợi ý. Nhóm rỗng là để người dùng tự chọn. */
    public static final Map<String, String> KNOWN = new LinkedHashMap<>();
    static {
        known("grab ?food", "Ăn uống");
        known("shopee ?food", "Ăn uống");
        known("be ?food", "Ăn uống");
        known("grab", "Đi lại");
        known("xanh ?sm|gsm green", "Đi lại");
        known("be group", "Đi lại");
        known("petrolimex|pvoil", "Đi lại");
        known("vietjet|vietnam ?airlines|bamboo airways", "Đi lại");
        known("highlands", "Ăn uống");
        known("phuc long|starbucks|the coffee house|katinat|trung nguyen", "Ăn uống");
        known("kfc|lotteria|jollibee|mcdonald|pizza hut|domino", "Ăn uống");
        known("circle ?k|gs ?25|ministop|family ?mart|7 ?eleven", "Ăn uống");
        known("winmart|vinmart|co ?opmart|bach hoa xanh|big ?c|lotte mart|aeon|mega market", "Thực phẩm");
        known("shopee|lazada|tiki|tiktok ?shop|sendo", "Mua sắm");
        known("the gioi di dong|dien may xanh|fpt ?shop|cellphones", "Mua sắm");
        known("evn(?: ?ha ?noi| ?hcmc?)?", "Sinh hoạt");
        known("sawaco|hawaco|nuoc sach", "Sinh hoạt");
        known("viettel|vinaphone|mobifone|fpt telecom|vnpt", "Sinh hoạt");
        known("netflix|spotify|youtube|cgv|lotte cinema|steam", "Giải trí");
        known("pharmacity|long chau|an khang", "Sức khỏe");
        known("pho [a-z]{2,}|com tam|bun [a-z]{2,}|tra sua", "Ăn uống");
    }

    public static final Pattern OWN_TRANSFER = Pattern.compile("\\b(?:noi bo|chuyen tien cho minh|rut tien|atm|gui tiet kiem|tiet kiem|tat toan|nap (?:tien )?vi|nap momo|nap zalopay|cash withdrawal|own account)\\b");
    public static final Pattern REFUND = Pattern.compile("\\b(?:hoan tien|hoan tra|refund|reversal)\\b");
    /** Mã giao dịch, số tài khoản, tiền tố ngân hàng tự thêm. */
    public static final Pattern NOISE = Pattern.compile("\\b(?:mbvcb|ibft|ft\\d+|ct den|ct di|tt|ref|trace|napas|pos|qr|vnpay|payoo|onepay|thanh toan|chuyen (?:tien|khoan)|ck|gd|giao dich|cho|tu|den|tai|don hang|ma)\\b|\\S*\\d{3,}\\S*|[.,;:_/|*+-]+");
    public static final Pattern PERSON_TRANSFER = Pattern.compile("^(?:.*\\b)?([a-z]+(?: [a-z]+){1,4}) (?:chuyen (?:tien|khoan)|ck)\\b.*");
    public static final Pattern LONG_NUMBER = Pattern.compile("\\d{6,}");

    private static void known(String words, String category) {
        KNOWN.put("\\b(?:" + words + ")\\b", category);
    }

    private MerchantPatterns() {
    }
}
