package vn.botnhacviec.bankfeed.utils;

import vn.botnhacviec.bankfeed.dto.BankAlert;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.bankfeed.constants.BankAlertPatterns.*;

/** Đọc tin báo biến động số dư, ví dụ “TK 0123 GD: -50,000VND 16/12 SD 1,200,000VND ND: TT CA PHE”. */
public final class BankAlertParser {

    private BankAlertParser() {
    }

    public static boolean looksLike(String raw) {
        String folded = ChatLanguage.fold(TextNormalizer.nfc(raw));
        return ACCOUNT.matcher(folded).find() && BANK_WORDS.matcher(folded).find();
    }

    /** Rỗng khi không phải tin ngân hàng, có mã OTP, hoặc không chắc tiền vào hay ra. */
    public static Optional<BankAlert> read(String raw, LocalDate today) {
        String text = SPACES.matcher(TextNormalizer.nfc(raw).strip()).replaceAll(" ");
        String folded = ChatLanguage.fold(text);
        if (!looksLike(text) || SECRET.matcher(folded).find()) return Optional.empty();
        String rest = BALANCE.matcher(folded).replaceAll(m -> " ".repeat(m.group().length()));
        Matcher signed = SIGNED.matcher(rest);
        if (signed.find()) return alert(signed.group(2), signed.group(1).equals("-"), text, folded, today);
        Matcher plain = AFTER_WORD.matcher(rest);
        boolean out = MONEY_OUT.matcher(rest).find();
        if (!plain.find() || out == MONEY_IN.matcher(rest).find()) return Optional.empty();
        return alert(plain.group(1), out, text, folded, today);
    }

    private static Optional<BankAlert> alert(String digits, boolean outgoing, String text, String folded, LocalDate today) {
        long amount = Long.parseLong(digits.replaceAll("[.,]", ""));
        return amount <= 0 ? Optional.empty() : Optional.of(new BankAlert(amount, outgoing, content(text, folded), day(folded, today)));
    }

    private static String content(String text, String folded) {
        for (var pattern : CONTENT) {
            Matcher found = pattern.matcher(folded);
            if (!found.find()) continue;
            String words = SEPARATORS.matcher(text.substring(found.start(1), found.end(1))).replaceAll(" ");
            String clean = SPACES.matcher(CODE.matcher(words).replaceAll(" ")).replaceAll(" ").strip();
            return clean.length() > MAX_CONTENT ? clean.substring(0, MAX_CONTENT).strip() : clean;
        }
        return "";
    }

    private static LocalDate day(String folded, LocalDate today) {
        for (Matcher date = DATE.matcher(folded); date.find(); ) {
            try {
                int year = date.group(3) == null ? today.getYear() : Integer.parseInt(date.group(3));
                var day = LocalDate.of(year < 100 ? CENTURY + year : year, Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)));
                if (day.isAfter(today) && date.group(3) == null) day = day.minusYears(1);
                if (!day.isAfter(today) && day.isAfter(today.minusDays(MAX_AGE_DAYS))) return day;
            } catch (DateTimeException ignored) {
                // Dãy số trông giống ngày, ví dụ mã giao dịch: xem tiếp
            }
        }
        return today;
    }
}
