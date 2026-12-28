package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.constants.ClauseSplitterMessages;
import vn.botnhacviec.conversation.constants.ClauseSplitterPatterns;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Tách câu chứa hai việc: "ăn sáng 35k, nhắc mình 5h chiều đón con". Chỉ tách khi mỗi vế tự nó đã đủ nghĩa,
 * còn lại để nguyên để không cắt nhầm nội dung một lời nhắc.
 */
public final class ClauseSplitter {
    private ClauseSplitter() {}

    public static List<String> split(String raw, LocalDateTime now, VietnameseTimeParser parser) {
        String text = TextNormalizer.nfc(raw).strip();
        if (text.length() > ConversationLimits.MAX_SPLIT_TEXT || ClauseSplitterPatterns.BANK_NOTICE.matcher(ChatLanguage.fold(text)).matches() || text.contains("\n") || text.startsWith("/") || ClauseSplitterPatterns.HOC_DAY_BOT_BAN.matcher(ChatLanguage.fold(text)).matches()) return List.of(text);
        var cut = ClauseSplitterPatterns.CUT.matcher(text);
        while (cut.find()) {
            String a = text.substring(0, cut.start()).strip(), b = text.substring(cut.end()).strip();
            if (a.length() < 3 || b.length() < 3) continue;
            boolean then = ChatLanguage.fold(text.substring(cut.start(), cut.end())).strip().equals(ConversationWords.THI);
            var parts = then && !ClauseSplitterPatterns.REMIND.matcher(a).matches() ? Optional.<List<String>>empty() : pair(a, b, now, parser);
            if (parts.isPresent()) return parts.get();
        }
        return List.of(text);
    }

    private static Optional<List<String>> pair(String a, String b, LocalDateTime now, VietnameseTimeParser parser) {
        boolean moneyA = money(a), moneyB = money(b), remindA = ClauseSplitterPatterns.REMIND.matcher(a).matches(), remindB = ClauseSplitterPatterns.REMIND.matcher(b).matches();
        boolean asksA = ClauseSplitterPatterns.ASKS.matcher(ChatLanguage.fold(a)).matches(), asksB = ClauseSplitterPatterns.ASKS.matcher(ChatLanguage.fold(b)).matches();
        if (ClauseSplitterPatterns.MUSING.matcher(ChatLanguage.fold(b)).matches()) return Optional.empty();
        boolean noteA = ChatInputParser.notePrefix(a).isPresent();
        if (remindB && !remindA && !moneyB && (moneyA && !asksA || noteA) && complete(b, now, parser)) return Optional.of(List.of(a, b));
        if (remindA && !remindB && !moneyA && moneyB && !asksB && ClauseSplitterPatterns.SPENT.matcher(ChatLanguage.fold(b)).matches() && complete(a, now, parser)) return Optional.of(List.of(a, b));
        if (moneyA && !remindA && !noteA && asksB && !moneyB && !asksA) return Optional.of(List.of(a, b));
        if (asksA && asksB && !moneyA && !moneyB && !remindA && !remindB) return Optional.of(List.of(a, b));
        if (remindA && !moneyA && !moneyB && !asksB && !noteA) {
            if (ClauseSplitterPatterns.JUST_ANOTHER_HOUR.matcher(ChatLanguage.fold(b)).matches()) return Optional.empty();
            String n = TimeWords.normalize(b, now.toLocalDate()), first = TimeWords.normalize(a, now.toLocalDate());
            if (!ClauseSplitterPatterns.CLOCK.matcher(n).find() && !ClauseSplitterPatterns.DATE.matcher(n).find() || ClauseSplitterPatterns.CLOCK.matcher(n).find() && ClauseSplitterPatterns.CLOCK.matcher(n).results().count() > 1) return Optional.empty();
            if (!remindB && !ClauseSplitterPatterns.CLOCK.matcher(n).find()) return Optional.empty();
            var date = ClauseSplitterPatterns.DATE.matcher(first);
            String second = remindB ? b : ClauseSplitterMessages.NHAC_TOI.formatted(b);
            if (!ClauseSplitterPatterns.DATE.matcher(n).find() && date.find()) second = ClauseSplitterMessages.NHAC_TOI_2.formatted(date.group(), ClauseSplitterPatterns.NHAC_MINH_TOI_TUI.matcher(b).replaceFirst(""));
            if (complete(a, now, parser) && complete(second, now, parser)) return Optional.of(List.of(a, second));
        }
        return Optional.empty();
    }

    private static boolean money(String s) {
        return MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(s))) && ClauseSplitterPatterns.MONEY_PATTERN_2.matcher(s).matches();
    }

    /** Một lời nhắc trọn vẹn: có việc và có giờ hoặc ngày, không lặp. */
    private static boolean complete(String s, LocalDateTime now, VietnameseTimeParser parser) {
        var parsed = parser.parse(ChatLanguage.reminder(ClauseSplitterPatterns.REMIND.matcher(s).matches() ? s : ClauseSplitterMessages.NHAC.formatted(s)), now);
        return parsed.ok() && parsed.recurrence() == null && parsed.content() != null && parsed.content().strip().length() >= 2 && TimeWords.leftover(parsed.content()).isEmpty();
    }
}
