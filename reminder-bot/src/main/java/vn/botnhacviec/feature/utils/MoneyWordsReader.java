package vn.botnhacviec.feature.utils;

import vn.botnhacviec.language.constants.SpendingTextPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.SpendingText;

import java.util.OptionalLong;
import java.util.regex.Matcher;

import static vn.botnhacviec.feature.constants.MoneyWordPatterns.*;

/** Đọc số tiền có đơn vị rõ trong câu: 50k, 1tr2, 250.000đ, “1 củ”. */
public final class MoneyWordsReader {

    private MoneyWordsReader() {
    }

    /** “6 cu” gõ không dấu là 6 củ. */
    private static String accent(String text) {
        return UNACCENTED_MILLION.matcher(text).replaceAll(MILLION_WITH_ACCENT);
    }

    /** Số tiền đầu tiên có đơn vị hoặc viết đủ số không. Rỗng nếu chỉ có con số trần. */
    public static OptionalLong first(String text) {
        Matcher match = SpendingTextPatterns.MONEY.matcher(ChatLanguage.fold(SpendingText.normalizeMoney(MoneyWords.expand(accent(text)))));
        while (match.find()) {
            if (match.group(2) == null && !GROUPED_NUMBER.matcher(match.group(1)).matches()) continue;
            return OptionalLong.of(SpendingText.parseAmount(match.group(1), match.group(2)));
        }
        return OptionalLong.empty();
    }

    /** Câu chỉ gồm một số tiền, có thể kèm “hết”, “tổng”. */
    public static OptionalLong only(String text) {
        String folded = ChatLanguage.fold(SpendingText.normalizeMoney(MoneyWords.expand(accent(text)))).strip();
        String bare = AMOUNT_TAIL.matcher(AMOUNT_LEAD.matcher(folded).replaceFirst("")).replaceFirst("");
        Matcher match = SpendingTextPatterns.MONEY.matcher(bare);
        if (!match.matches() || match.group(2) == null && !FULL_NUMBER.matcher(match.group(1)).matches()) return OptionalLong.empty();
        return OptionalLong.of(SpendingText.parseAmount(match.group(1), match.group(2)));
    }
}
