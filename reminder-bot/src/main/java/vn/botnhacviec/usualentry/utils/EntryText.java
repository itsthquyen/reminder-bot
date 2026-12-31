package vn.botnhacviec.usualentry.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.SpendingText;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.usualentry.dto.PastEntry;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.Optional;

import static vn.botnhacviec.usualentry.constants.UsualEntryConstants.HUNDRED_THOUSAND;
import static vn.botnhacviec.usualentry.constants.UsualEntryConstants.MILLION;
import static vn.botnhacviec.usualentry.constants.UsualEntryConstants.THOUSAND;
import static vn.botnhacviec.usualentry.constants.UsualEntryMessages.EXACT;
import static vn.botnhacviec.usualentry.constants.UsualEntryMessages.MILLIONS;
import static vn.botnhacviec.usualentry.constants.UsualEntryMessages.MILLIONS_AND;
import static vn.botnhacviec.usualentry.constants.UsualEntryMessages.SAY;
import static vn.botnhacviec.usualentry.constants.UsualEntryMessages.SAY_SPEND;
import static vn.botnhacviec.usualentry.constants.UsualEntryMessages.THOUSANDS;

/** Viết một khoản đã ghi thành câu ngắn như người dùng gõ, để bấm nút cũng đi đúng đường của câu gõ tay. */
public final class EntryText {

    private EntryText() {
    }

    /** “cà phê 25k”. Rỗng khi bot đọc lại câu đó mà ra tên khác hoặc số tiền khác: thà không có nút còn hơn ghi sai. */
    public static Optional<String> of(PastEntry entry, LocalDateTime now) {
        String said = SAY.formatted(entry.label(), amount(entry.amount()));
        if (readsBack(said, entry, now)) return Optional.of(said);
        String spend = SAY_SPEND.formatted(said);
        return readsBack(spend, entry, now) ? Optional.of(spend) : Optional.empty();
    }

    public static String amount(long amount) {
        if (amount >= MILLION && amount % HUNDRED_THOUSAND == 0) {
            long rest = amount % MILLION / HUNDRED_THOUSAND;
            return rest == 0 ? MILLIONS.formatted(amount / MILLION) : MILLIONS_AND.formatted(amount / MILLION, rest);
        }
        return amount % THOUSAND == 0 ? THOUSANDS.formatted(amount / THOUSAND) : EXACT.formatted(amount);
    }

    private static boolean readsBack(String said, PastEntry entry, LocalDateTime now) {
        String plain = SpendingText.normalizeMoney(said);
        try {
            if (MoneyIntent.detect(plain, now.toLocalDate(), now.toLocalTime(), false) != MoneyIntent.EXPENSE) return false;
            var read = SpendingText.parse(MoneyIntent.prepare(plain), now.toLocalDate());
            return read != null && read.amount() == entry.amount() && read.day().equals(now.toLocalDate())
                    && ChatLanguage.fold(read.label()).equals(ChatLanguage.fold(entry.label()));
        } catch (IllegalArgumentException | ArithmeticException | DateTimeException e) {
            return false;
        }
    }
}
