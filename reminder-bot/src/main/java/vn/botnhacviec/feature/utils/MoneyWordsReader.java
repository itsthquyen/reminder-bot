package vn.botnhacviec.feature.utils;

import vn.botnhacviec.expense.constants.SpendingTextPatterns;
import vn.botnhacviec.expense.utils.SpendingText;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;

import java.util.OptionalLong;
import java.util.regex.Matcher;

/** Đọc số tiền có đơn vị rõ trong câu: 50k, 1tr2, 250.000đ, “1 củ”. */
public final class MoneyWordsReader {

    private MoneyWordsReader() {
    }

    /** Số tiền đầu tiên có đơn vị hoặc viết đủ số không. Rỗng nếu chỉ có con số trần. */
    public static OptionalLong first(String text) {
        Matcher match = SpendingTextPatterns.MONEY.matcher(ChatLanguage.fold(SpendingText.normalizeMoney(MoneyWords.expand(text))));
        while (match.find()) {
            if (match.group(2) == null && !match.group(1).matches("\\d{1,3}(?:[.,]\\d{3})+")) continue;
            return OptionalLong.of(SpendingText.parseAmount(match.group(1), match.group(2)));
        }
        return OptionalLong.empty();
    }

    /** Câu chỉ gồm một số tiền, có thể kèm “hết”, “tổng”. */
    public static OptionalLong only(String text) {
        String folded = ChatLanguage.fold(SpendingText.normalizeMoney(MoneyWords.expand(text))).strip();
        String bare = folded.replaceFirst("^(?:het|tong|tat ca|tong cong|la|khoang|chung|mat)\\s+", "").replaceFirst("\\s+(?:thoi|nha|nhe|a)$", "");
        Matcher match = SpendingTextPatterns.MONEY.matcher(bare);
        if (!match.matches() || match.group(2) == null && !match.group(1).matches("\\d{1,3}(?:[.,]\\d{3})+|[1-9]\\d{3,}")) return OptionalLong.empty();
        return OptionalLong.of(SpendingText.parseAmount(match.group(1), match.group(2)));
    }
}
