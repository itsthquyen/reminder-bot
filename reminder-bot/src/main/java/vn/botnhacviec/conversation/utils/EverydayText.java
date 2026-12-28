package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.EverydayTextMessages;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class EverydayText {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern(DateFormats.DAY);

    public static LocalTime eventTime(Reminder r, AppUser user) { return at(r, user).toLocalTime(); }

    public static boolean bareAmount(String raw) {
        String f = EverydayTextPatterns.BARE_AMOUNT_PATTERN.matcher(
                EverydayTextPatterns.CHI.matcher(ChatLanguage.fold(MoneyWords.expand("chi " + raw.strip()))).replaceFirst(""))
                .replaceAll("").strip();
        return EverydayTextPatterns.BARE_AMOUNT_PATTERN_2.matcher(f).matches();
    }

    /** Số tiền duy nhất trong câu nếu ngoài nó chỉ còn từ đệm. */
    public static String amountOnly(String s, FollowUpText.Words fill, String more) {
        String spoken = MoneyWords.expand(s);
        var m = EverydayTextPatterns.BARE_AMOUNT_PATTERN_2.matcher(ChatLanguage.fold(spoken));
        if (!m.find()) return null;
        String value = compact(spoken.substring(m.start(1), m.end(1)));
        var extra = Set.of(more.split(" "));
        for (String w : EverydayTextPatterns.AMOUNT_ONLY_PATTERN.split(TextNormalizer.lower(spoken.substring(0, m.start(1)) + " "
                + spoken.substring(m.end(1)))))
            if (!w.isEmpty() && !fill.has(w, false) && !extra.contains(w)) return null;
        return value;
    }

    /** Câu có số tiền nhưng không phải khoản người nói vừa thu hay chi. */
    public static boolean notMine(String text) {
        String low = TextNormalizer.lower(text);
        return EverydayTextPatterns.NOT_MINE.matcher(low).matches() || EverydayTextPatterns.NAMED_OTHER.matcher(text).matches()
                || EverydayTextPatterns.MEASURE.matcher(low).matches() || EverydayTextPatterns.DIALECT_QUESTION.matcher(low).matches();
    }

    /** Câu nói chỉ để hỏi, không có từ nào có thể làm đổi dữ liệu. Chỉ những câu này được trả lời thẳng từ giọng nói. */
    public static boolean readOnly(String text) {
        String low = TextNormalizer.lower(TextNormalizer.nfc(text)).strip();
        return low.length() <= ConversationLimits.MAX_EVERYDAY_TEXT && !low.contains("\n") && !low.startsWith("/") && !ChatLanguage.sensitive(text)
                && EverydayTextPatterns.ASKING.matcher(low).matches() && !EverydayTextPatterns.CHANGING.matcher(low).matches()
                        && !MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(low)));
    }

    public static LocalDateTime at(Reminder r, AppUser user) { return LocalDateTime.ofInstant(r.getEventAt(), user.zone()); }

    public static int weekday(String word) {
        return word.matches("\\d") ? Integer.parseInt(word) - 1 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(word) + 1;
    }

    /** "đổi thành 5h30" của lịch 6h sáng là 5h30 sáng: chọn nửa ngày gần giờ cũ nhất. */
    public static LocalTime near(LocalTime chosen, String phrase, LocalTime old) {
        var hour = EverydayTextPatterns.GIO_RUOI.matcher(phrase);
        if (!hour.find()) return chosen;
        int h = Integer.parseInt(hour.group(1));
        var other = chosen.plusHours(12);
        return h >= 1 && h <= 12 && Math.abs(Duration.between(old, other).toMinutes()) < Math.abs(Duration.between(old, chosen).toMinutes()) ? other : chosen;
    }

    /** "ngày 20", "ngày hai mươi tháng sáu", "20/12": lần tới của ngày đó. Null nếu câu không nêu ngày. */
    public static LocalDate onDate(String s, LocalDate today) {
        var m = EverydayTextPatterns.NGAY_THANG_NAM.matcher(ChatLanguage.fold(TimeWords.normalize(s, today)));
        if (!m.find()) return null;
        int d = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(4));
        String month = m.group(1) != null ? m.group(2) : m.group(5), year = m.group(1) != null ? m.group(3) : m.group(6);
        try {
            if (month == null) {
                for (var ym = YearMonth.from(today); ; ym = ym.plusMonths(1)) if (d <= ym.lengthOfMonth() && !ym.atDay(d).isBefore(today)) return ym.atDay(d);
            }
            if (year != null) return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), d);
            var day = LocalDate.of(today.getYear(), Integer.parseInt(month), d);
            return day.isBefore(today) ? day.plusYears(1) : day;
        } catch (DateTimeException e) { return null; }
    }

    // ------------------------------------------------------------------ báo cáo, hỏi tiền

    public static String period(String f, LocalDate today) {
        var days = EverydayTextPatterns.NGAY_QUA_GAN_DAY.matcher(f);
        if (days.find()) return EverydayTextMessages.TU_DEN.formatted(DAY.format(today.minusDays(Math.max(0,
                Long.parseLong(days.group(1)) - 1))), DAY.format(today));
        var month = EverydayTextPatterns.THANG.matcher(f);
        if (month.find()) return month.group();
        if (EverydayTextPatterns.HOM_QUA_WA_BUA.matcher(f).matches()) return EverydayTextMessages.HOM_QUA;
        if (EverydayTextPatterns.HOM_KIA.matcher(f).matches()) return EverydayTextMessages.HOM_KIA;
        if (EverydayTextPatterns.TUAN_TRUOC_ROI_VUA.matcher(f).matches()) return EverydayTextMessages.TUAN_TRUOC;
        if (EverydayTextPatterns.TUAN_NAY_MAY_HOM.matcher(f).matches()) return EverydayTextMessages.TUAN_NAY;
        if (EverydayTextPatterns.THANG_TRUOC_ROI_VUA.matcher(f).matches()) return EverydayTextMessages.THANG_TRUOC;
        if (EverydayTextPatterns.THANG_2.matcher(f).matches()) return EverydayTextMessages.THANG_NAY;
        if (EverydayTextPatterns.HOM_NAY_BUA_NI.matcher(f).matches()) return EverydayTextMessages.HOM_NAY;
        return "";
    }

    public static String compact(String amount) { return amount.replaceAll("\\s+", ""); }

    /** Ngày đã qua trong năm nay, null nếu sai hoặc ở tương lai. */
    public static LocalDate pastDay(String word, LocalDate today) {
        if (word.equals(ConversationWords.HOM_QUA) || word.equals(ConversationWords.BUA_QUA)) return today.minusDays(1);
        if (word.equals(ConversationWords.HOM_KIA)) return today.minusDays(2);
        try {
            String[] p = word.split("/");
            var day = LocalDate.of(today.getYear(), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
            return day.isAfter(today) ? null : day;
        } catch (DateTimeException e) { return null; }
    }

    public static String labels(List<EntryView> entries) {
        return String.join(", ", entries.stream().map(EntryView::label).toList());
    }

    public static EntryView byLabel(List<EntryView> latest, String key) {
        String k = key.strip();
        if (k.length() < 2) return null;
        var exact = latest.stream().filter(e -> ChatLanguage.fold(e.label()).equals(k)).toList();
        if (exact.isEmpty()) exact = latest.stream().filter(e -> (" " + ChatLanguage.fold(e.label()) + " ").contains(" " + k + " ")).toList();
        return exact.size() == 1 ? exact.getFirst() : null;
    }

    public static String money(long n) { return String.format(Locale.GERMANY, EverydayTextMessages.MONEY_TEXT, n); }

    public static String noun(String part) {
        return part == null ? "" : EverydayTextPatterns.CAI_LICH_NHAC_BAO.matcher(part).replaceAll(" ")
                .replaceAll("\\s+", " ").strip();
    }

    private EverydayText() {
    }
}
