package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ClauseSplitterMessages;
import vn.botnhacviec.conversation.constants.ClauseSplitterPatterns;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;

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
        if (text.length() > ConversationLimits.MAX_SPLIT_TEXT
                || ClauseSplitterPatterns.BANK_NOTICE.matcher(ChatLanguage.fold(text)).matches() || text.contains("\n")
                || text.startsWith("/") || ClauseSplitterPatterns.HOC_DAY_BOT_BAN.matcher(ChatLanguage.fold(text))
                .matches()) return List.of(text);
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
        return Decision.firstOf(new ClausePair(a, b, now, parser), null,
                ClauseSplitter::readBoth, ClauseSplitter::reminderAndMoney, ClauseSplitter::questions, ClauseSplitter::twoReminders);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class ClausePair {
        private final String a;
        private final String b;
        private final LocalDateTime now;
        private final VietnameseTimeParser parser;
        private boolean moneyA;
        private boolean moneyB;
        private boolean remindA;
        private boolean remindB;
        private boolean asksA;
        private boolean asksB;
        private boolean noteA;

        private ClausePair(String a, String b, LocalDateTime now, VietnameseTimeParser parser) {
            this.a = a;
            this.b = b;
            this.now = now;
            this.parser = parser;
        }
    }

    /** Mỗi vế nói về tiền, nhắc việc, câu hỏi hay ghi chú. */
    private static Decision<Optional<List<String>>> readBoth(ClausePair turn) {
        turn.moneyA = money(turn.a);
        turn.moneyB = money(turn.b);
        turn.remindA = ClauseSplitterPatterns.REMIND.matcher(turn.a).matches();
        turn.remindB = ClauseSplitterPatterns.REMIND.matcher(turn.b).matches();
        turn.asksA = ClauseSplitterPatterns.ASKS.matcher(ChatLanguage.fold(turn.a)).matches();
        turn.asksB = ClauseSplitterPatterns.ASKS.matcher(ChatLanguage.fold(turn.b)).matches();
        if (ClauseSplitterPatterns.MUSING.matcher(ChatLanguage.fold(turn.b)).matches()) return Decision.of(Optional.empty());
        turn.noteA = ChatInputParser.notePrefix(turn.a).isPresent();
        return Decision.next();
    }

    /** Một vế nhắc việc, một vế về tiền. */
    private static Decision<Optional<List<String>>> reminderAndMoney(ClausePair turn) {
        if (turn.remindB && !turn.remindA && !turn.moneyB && (turn.moneyA && !turn.asksA || turn.noteA)
                && complete(turn.b, turn.now, turn.parser)) return Decision.of(Optional.of(List.of(turn.a, turn.b)));
        if (turn.remindA && !turn.remindB && !turn.moneyA && turn.moneyB && !turn.asksB
                && ClauseSplitterPatterns.SPENT.matcher(ChatLanguage.fold(turn.b)).matches()
                && complete(turn.a, turn.now, turn.parser)) return Decision.of(Optional.of(List.of(turn.a, turn.b)));
        return Decision.next();
    }

    /** Ghi tiền rồi hỏi, hoặc hai câu hỏi. */
    private static Decision<Optional<List<String>>> questions(ClausePair turn) {
        if (turn.moneyA && !turn.remindA && !turn.noteA && turn.asksB && !turn.moneyB && !turn.asksA) return Decision.of(Optional.of(List.of(turn.a, turn.b)));
        if (turn.asksA && turn.asksB && !turn.moneyA && !turn.moneyB && !turn.remindA
                && !turn.remindB) return Decision.of(Optional.of(List.of(turn.a, turn.b)));
        return Decision.next();
    }

    /** Hai lời nhắc: vế sau dùng lại ngày của vế trước. */
    private static Decision<Optional<List<String>>> twoReminders(ClausePair turn) {
        if (turn.remindA && !turn.moneyA && !turn.moneyB && !turn.asksB && !turn.noteA) {
            if (ClauseSplitterPatterns.JUST_ANOTHER_HOUR.matcher(ChatLanguage.fold(turn.b)).matches()) return Decision.of(Optional.empty());
            String n = TimeWords.normalize(turn.b, turn.now.toLocalDate());
            String first = TimeWords.normalize(turn.a, turn.now.toLocalDate());
            if (!ClauseSplitterPatterns.CLOCK.matcher(n).find() && !ClauseSplitterPatterns.DATE.matcher(n).find()
                    || ClauseSplitterPatterns.CLOCK.matcher(n).find()
                    && ClauseSplitterPatterns.CLOCK.matcher(n).results().count() > 1) return Decision.of(Optional.empty());
            if (!turn.remindB && !ClauseSplitterPatterns.CLOCK.matcher(n).find()) return Decision.of(Optional.empty());
            var date = ClauseSplitterPatterns.DATE.matcher(first);
            String second = turn.remindB ? turn.b : ClauseSplitterMessages.NHAC_TOI.formatted(turn.b);
            if (!ClauseSplitterPatterns.DATE.matcher(n).find() && date.find()) second =
                    ClauseSplitterMessages.NHAC_TOI_2.formatted(date.group(), ClauseSplitterPatterns.NHAC_MINH_TOI_TUI.matcher(turn.b)
                    .replaceFirst(""));
            if (complete(turn.a, turn.now, turn.parser) && complete(second, turn.now, turn.parser)) return Decision.of(Optional.of(List.of(turn.a, second)));
        }
        return Decision.of(Optional.empty());
    }

    private static boolean money(String s) {
        return MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(s))) && ClauseSplitterPatterns.MONEY_PATTERN_2.matcher(s).matches();
    }

    /** Một lời nhắc trọn vẹn: có việc và có giờ hoặc ngày, không lặp. */
    private static boolean complete(String s, LocalDateTime now, VietnameseTimeParser parser) {
        var parsed = parser.parse(ChatLanguage.reminder(ClauseSplitterPatterns.REMIND.matcher(s).matches() ? s
                : ClauseSplitterMessages.NHAC.formatted(s)), now);
        return parsed.ok() && parsed.recurrence() == null && parsed.content() != null && parsed.content().strip().length() >= 2
                && TimeWords.leftover(parsed.content()).isEmpty();
    }
}
