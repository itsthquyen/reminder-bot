package vn.botnhacviec.bankfeed.utils;

import vn.botnhacviec.bankfeed.dto.EventTrace;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.transferqr.constants.Bank;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.botnhacviec.bankfeed.constants.BankAlertPatterns.*;

/** Lấy tên ngân hàng, đuôi tài khoản, giờ và số dư trong một tin báo. */
public final class AlertTraceReader {

    private AlertTraceReader() {
    }

    public static EventTrace read(String raw) {
        String said = SPACES.matcher(ChatLanguage.fold(TextNormalizer.nfc(raw))).replaceAll(" ").strip();
        // Nội dung chuyển khoản hay nhắc tên ngân hàng của người nhận, nên chỉ tìm ở phần trước đó
        String head = said.substring(0, contentAt(said));
        String account = digits(ACCOUNT, said);
        if (account == null) account = digits(CARD, said);
        String balance = digits(BALANCE, said);
        Matcher clock = CLOCK.matcher(said);
        Integer minute = clock.find() ? Integer.parseInt(clock.group(1)) * MINUTES_PER_HOUR + Integer.parseInt(clock.group(2)) : null;
        return new EventTrace(Bank.in(head).map(Bank::label).orElse(null), account == null || account.length() < ACCOUNT_TAIL ? null
                : account.substring(account.length() - ACCOUNT_TAIL), minute,
                balance == null || balance.isEmpty() || balance.length() > MAX_DIGITS ? null : Long.valueOf(balance));
    }

    private static int contentAt(String said) {
        int at = said.length();
        for (Pattern pattern : CONTENT) {
            Matcher found = pattern.matcher(said);
            if (found.find()) at = Math.min(at, found.start(1));
        }
        return at;
    }

    private static String digits(Pattern pattern, String said) {
        Matcher found = pattern.matcher(said);
        return found.find() ? NOT_DIGITS.matcher(found.group()).replaceAll("") : null;
    }
}
