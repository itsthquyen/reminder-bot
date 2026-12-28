package vn.botnhacviec.journal.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.journal.constants.JournalCodes;
import vn.botnhacviec.journal.constants.JournalConstants;
import vn.botnhacviec.journal.constants.JournalMessages;
import vn.botnhacviec.journal.constants.JournalWords;
import vn.botnhacviec.journal.constants.MoodWords;
import vn.botnhacviec.journal.domain.JournalEntry;
import vn.botnhacviec.journal.service.JournalReader;
import vn.botnhacviec.journal.service.JournalService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.journal.constants.JournalPatterns.*;

@Service
public class JournalReaderImpl implements JournalReader {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JournalService journal;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public JournalReaderImpl(JournalService journal, FeatureContextService contexts, WhenReader when) {
        this.journal = journal;
        this.contexts = contexts;
        this.when = when;
    }

    public static String name(LocalDate day) {
        return VnFormat.dayName(day.getDayOfWeek()) + " " + DAY.format(day);
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        LocalDate today = message.today();
        boolean talking = context != null;
        if (PRIVACY.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of(JournalCodes.JOURNAL_HELP)
                .with(ResultFields.TOPIC, "privacy").say(JournalMessages.PRIVACY)));
        if (THIS_MONTH.matcher(said).matches()) return Optional.of(list(message, today.withDayOfMonth(1)));
        Matcher wrote = WROTE_ON.matcher(said);
        if (wrote.matches()) return day(message, wrote.group(1)).map(d -> show(message, d, said(d, today)));
        Matcher search = SEARCH.matcher(said);
        if (search.matches()) return Optional.of(search(message, message.original(search, 1)));
        if (!talking && journal.all(message.userId()).isEmpty()) return Optional.empty();
        if (LAST_YEAR.matcher(said).matches()) return Optional.of(show(message, today.minusYears(1), "last_year"));
        if (COUNT.matcher(said).matches()) return Optional.of(count(message));
        if (MOOD.matcher(said).matches()) return Optional.of(mood(message));
        if (!talking) return Optional.empty();
        if (READ.matcher(said).matches()) return Optional.of(show(message, context.value().isEmpty() ? today : LocalDate.parse(context.value()), "today"));
        if (EXPORT.matcher(said).matches()) return Optional.of(export(message));
        Matcher then = THEN.matcher(said);
        return then.matches() ? day(message, then.group(1)).map(d -> show(message, d, said(d, today))) : Optional.empty();
    }

    private static String said(LocalDate day, LocalDate today) {
        return day.equals(today.minusDays(1)) ? "yesterday" : day.equals(today.minusDays(2)) ? "two_days_ago" : day.toString();
    }

    private Optional<LocalDate> day(FeatureMessage message, String said) {
        return switch (said) {
            case JournalWords.HOM_QUA -> Optional.of(message.today().minusDays(1));
            case JournalWords.HOM_KIA -> Optional.of(message.today().minusDays(2));
            case JournalWords.HOM_NAY -> Optional.of(message.today());
            default -> when.date(said, message.now()).map(d -> d.isAfter(message.today()) ? d.minusYears(1) : d);
        };
    }

    private FeatureResult keep(FeatureMessage message, FeatureResult result) {
        contexts.open(message.accountId(), FeatureKind.JOURNAL, JournalConstants.SHOWN_STEP, message.today().toString());
        return result;
    }

    private FeatureResult show(FeatureMessage message, LocalDate day, String date) {
        contexts.open(message.accountId(), FeatureKind.JOURNAL, JournalConstants.SHOWN_STEP, day.toString());
        return FeatureResult.of(JournalCodes.JOURNAL_SHOW).with(ResultFields.DATE, date)
                .say(journal.on(message.userId(), day).map(e ->
                JournalMessages.SHOW.formatted(name(day), e.getMood() == null ? ""
                : JournalMessages.MOOD.formatted(e.getMood()), e.getContent()))
                .orElse(JournalMessages.SHOW_NONE.formatted(name(day))));
    }

    private static String lines(List<JournalEntry> entries) {
        return entries.stream().limit(JournalConstants.MAX_LISTED)
                .map(e -> JournalMessages.LIST_LINE.formatted(DAY.format(e.getDay()), preview(e.getContent())))
                .collect(Collectors.joining());
    }

    private static String preview(String text) {
        String line = text.replace("\n", " · ");
        return line.length() <= JournalConstants.PREVIEW_LENGTH ? line : line.substring(0, JournalConstants.PREVIEW_LENGTH) + "…";
    }

    private FeatureResult list(FeatureMessage message, LocalDate from) {
        var found = journal.all(message.userId()).stream().filter(e -> !e.getDay().isBefore(from)).toList();
        return keep(message, FeatureResult.of(JournalCodes.JOURNAL_LIST).with(ResultFields.RANGE, "month")
                .say(found.isEmpty() ? JournalMessages.LIST_NONE.formatted(JournalMessages.THIS_MONTH)
                : JournalMessages.LIST.formatted(JournalMessages.THIS_MONTH, found.size(), lines(found))));
    }

    private FeatureResult search(FeatureMessage message, String words) {
        String wanted = ChatLanguage.fold(words);
        var found = journal.all(message.userId()).stream().filter(e -> ChatLanguage.fold(e.getContent()).contains(wanted)).toList();
        return keep(message, FeatureResult.of(JournalCodes.JOURNAL_SEARCH).with(ResultFields.TEXT, words)
                .say(found.isEmpty() ? JournalMessages.FOUND_NONE.formatted(words)
                : JournalMessages.FOUND.formatted(found.size(), words, lines(found))));
    }

    private FeatureResult count(FeatureMessage message) {
        var all = journal.all(message.userId());
        long month = all.stream().filter(e -> !e.getDay().isBefore(message.today().withDayOfMonth(1))).count();
        return keep(message, FeatureResult.of(JournalCodes.JOURNAL_REPORT).with(ResultFields.FIELD, "count")
                .say(JournalMessages.COUNT.formatted(all.size(), month)));
    }

    private FeatureResult mood(FeatureMessage message) {
        var moods = journal.all(message.userId()).stream().filter(e -> !e.getDay().isBefore(message.today().with(DayOfWeek.MONDAY)))
                .map(JournalEntry::getMood).filter(Objects::nonNull).toList();
        var result = FeatureResult.of(JournalCodes.JOURNAL_REPORT).with(ResultFields.FIELD, "mood");
        if (moods.isEmpty()) return keep(message, result.say(JournalMessages.MOOD_NONE));
        long good = moods.stream().filter(m -> m >= MoodWords.GOOD_FROM).count();
        String average = BigDecimal.valueOf(moods.stream().mapToInt(Integer::intValue).sum())
                .divide(BigDecimal.valueOf(moods.size()), 1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
        return keep(message, result.say(JournalMessages.MOOD_REPORT.formatted(average, moods.size(), good, moods.size() - good)));
    }

    private FeatureResult export(FeatureMessage message) {
        var all = journal.all(message.userId());
        return keep(message, FeatureResult.of(JournalCodes.EXPORT).with(ResultFields.KIND, "journal")
                .say(JournalMessages.EXPORT.formatted(Math.min(all.size(), JournalConstants.MAX_LISTED), lines(all))));
    }
}
