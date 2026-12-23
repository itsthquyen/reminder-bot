package vn.botnhacviec.bankstatement.utils;

import vn.botnhacviec.bankstatement.constants.MerchantPatterns;
import vn.botnhacviec.bankstatement.constants.StatementConstants;
import vn.botnhacviec.bankstatement.constants.StatementRowKind;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Đoán người bán và nhóm chi từ nội dung chuyển khoản. */
public final class MerchantReader {

    private static final int FEW_WORDS = 5;
    private static final Map<Pattern, String> KNOWN = new LinkedHashMap<>();
    static {
        MerchantPatterns.KNOWN.forEach((words, category) -> KNOWN.put(Pattern.compile(words), category));
    }

    private MerchantReader() {
    }

    /** Tên người bán viết hoa như trên sao kê; không rõ thì là vài chữ đầu của nội dung. */
    public static String merchant(String description) {
        String folded = ChatLanguage.fold(description);
        for (var known : KNOWN.keySet()) {
            var found = known.matcher(folded);
            if (found.find()) return description.substring(found.start(), found.end()).strip();
        }
        String rest = MerchantPatterns.NOISE.matcher(folded).replaceAll(" ").replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) return cut(withoutNumbers(description));
        String[] words = rest.split(" ");
        return cut(String.join(" ", java.util.Arrays.copyOf(words, Math.min(words.length, FEW_WORDS))));
    }

    public static String category(String description) {
        String folded = ChatLanguage.fold(description);
        return KNOWN.entrySet().stream().filter(k -> k.getKey().matcher(folded).find()).map(Map.Entry::getValue).findFirst().orElse(null);
    }

    public static StatementRowKind kind(String description, boolean outgoing) {
        String folded = ChatLanguage.fold(description);
        if (MerchantPatterns.OWN_TRANSFER.matcher(folded).find()) return StatementRowKind.OWN_TRANSFER;
        return !outgoing && MerchantPatterns.REFUND.matcher(folded).find() ? StatementRowKind.REFUND : StatementRowKind.NORMAL;
    }

    /** Nội dung dùng làm tên khoản: bỏ số tài khoản và mã giao dịch dài. */
    public static String withoutNumbers(String description) {
        return MerchantPatterns.LONG_NUMBER.matcher(description).replaceAll("").replaceAll("\\s+", " ").strip();
    }

    private static String cut(String text) {
        return text.length() <= StatementConstants.MAX_MERCHANT ? text : text.substring(0, StatementConstants.MAX_MERCHANT);
    }
}
