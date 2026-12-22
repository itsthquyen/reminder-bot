package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Tách câu chứa hai việc: "ăn sáng 35k, nhắc mình 5h chiều đón con". Chỉ tách khi mỗi vế tự nó đã đủ nghĩa,
 * còn lại để nguyên để không cắt nhầm nội dung một lời nhắc.
 */
public final class ClauseSplitter {
    private ClauseSplitter() {}
    private static final String F = "(?iuU)";
    private static final Pattern CUT = Pattern.compile(F + ",\\s+(?:(?:và|còn|rồi|với|thì) )?|[.;]\\s+|\\s+(?:và|còn|với|rồi|thì)\\s+");
    private static final Pattern REMIND = Pattern.compile(F + "(?:^|.*\\s)(?:nhắc|nhac)(?=\\s).*");
    private static final Pattern CLOCK = Pattern.compile(F + "(?<![\\p{L}\\d])\\d{1,2}(?:[hg:]\\d{0,2}| giờ| rưỡi)(?![\\p{L}\\d])");
    private static final Pattern DATE = Pattern.compile(F + "(?<![\\p{L}\\d/])(?:(?:thứ [2-7]|thứ (?:hai|ba|tư|năm|sáu|bảy)|t[2-7]|chủ nhật|cn)(?: tuần (?:sau|tới))?|ngày mai|mai|ngày kia|mốt|hôm nay|tối nay|chiều nay|(?:ngày )?\\d{1,2}/\\d{1,2}|ngày \\d{1,2})(?![\\p{L}\\d])");
    public static final Pattern SPENT = Pattern.compile("^(?:vua |moi |da )?(?:an|uong|mua|ca phe|cf|do xang|xang|grab|taxi|gui xe|dong|tra|chi|nop|di cho|com|pho|bun|thu|luong|sang an|trua an|toi an)\\b.*");
    private static final Pattern ASKS = Pattern.compile(".*(?:\\b(?:bao nhieu|gi|nao|may|dau)(?: roi| khong| the| vay)*|\\bco .+ khong|\\?)$");

    public static List<String> split(String raw, LocalDateTime now, VietnameseTimeParser parser) {
        String text = TextNormalizer.nfc(raw).strip();
        if (text.length() > 200 || text.contains("\n") || text.startsWith("/") || ChatLanguage.fold(text).matches("^(?:hoc|day bot|day ban) ?:.*|.*\\b(?:hoac|neu|gia su|gia ma)\\b.*|.*\\b(?:nghia la|la hieu)\\b.*")) return List.of(text);
        var cut = CUT.matcher(text);
        while (cut.find()) {
            String a = text.substring(0, cut.start()).strip(), b = text.substring(cut.end()).strip();
            if (a.length() < 3 || b.length() < 3) continue;
            boolean then = ChatLanguage.fold(text.substring(cut.start(), cut.end())).strip().equals("thi");
            var parts = then && !REMIND.matcher(a).matches() ? Optional.<List<String>>empty() : pair(a, b, now, parser);
            if (parts.isPresent()) return parts.get();
        }
        return List.of(text);
    }

    private static Optional<List<String>> pair(String a, String b, LocalDateTime now, VietnameseTimeParser parser) {
        boolean moneyA = money(a), moneyB = money(b), remindA = REMIND.matcher(a).matches(), remindB = REMIND.matcher(b).matches();
        boolean asksA = ASKS.matcher(ChatLanguage.fold(a)).matches(), asksB = ASKS.matcher(ChatLanguage.fold(b)).matches();
        boolean noteA = ChatInputParser.notePrefix(a).isPresent();
        if (remindB && !remindA && !moneyB && (moneyA && !asksA || noteA) && complete(b, now, parser)) return Optional.of(List.of(a, b));
        if (remindA && !remindB && !moneyA && moneyB && !asksB && SPENT.matcher(ChatLanguage.fold(b)).matches() && complete(a, now, parser)) return Optional.of(List.of(a, b));
        if (moneyA && !remindA && !noteA && asksB && !moneyB && !asksA) return Optional.of(List.of(a, b));
        if (asksA && asksB && !moneyA && !moneyB && !remindA && !remindB) return Optional.of(List.of(a, b));
        if (remindA && !moneyA && !moneyB && !asksB && !noteA) {
            String n = TimeWords.normalize(b, now.toLocalDate()), first = TimeWords.normalize(a, now.toLocalDate());
            if (!CLOCK.matcher(n).find() && !DATE.matcher(n).find() || CLOCK.matcher(n).find() && CLOCK.matcher(n).results().count() > 1) return Optional.empty();
            if (!remindB && !CLOCK.matcher(n).find()) return Optional.empty();
            var date = DATE.matcher(first);
            String second = remindB ? b : "nhắc tôi " + b;
            if (!DATE.matcher(n).find() && date.find()) second = "nhắc tôi " + date.group() + " " + b.replaceFirst(F + "\\b(?:nhắc|nhac)(?: (?:mình|tôi|tui|minh|toi))?\\s", "");
            if (complete(a, now, parser) && complete(second, now, parser)) return Optional.of(List.of(a, second));
        }
        return Optional.empty();
    }

    private static boolean money(String s) {
        return EverydayPhraseService.MoneyLike.has(ChatLanguage.fold(MoneyWords.expand(s))) && s.matches("(?U).*\\p{L}{2,}.*");
    }

    /** Một lời nhắc trọn vẹn: có việc và có giờ hoặc ngày, không lặp. */
    private static boolean complete(String s, LocalDateTime now, VietnameseTimeParser parser) {
        var parsed = parser.parse(ChatLanguage.reminder(REMIND.matcher(s).matches() ? s : "nhắc " + s), now);
        return parsed.ok() && parsed.recurrence() == null && parsed.content() != null && parsed.content().strip().length() >= 2 && TimeWords.leftover(parsed.content()).isEmpty();
    }
}
