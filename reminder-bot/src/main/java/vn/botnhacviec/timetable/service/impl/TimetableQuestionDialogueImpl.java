package vn.botnhacviec.timetable.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.timetable.constants.TimetableCodes;
import vn.botnhacviec.timetable.constants.TimetableConstants;
import vn.botnhacviec.timetable.constants.TimetableMessages;
import vn.botnhacviec.timetable.constants.TimetableWords;
import vn.botnhacviec.timetable.domain.TimetableSlot;
import vn.botnhacviec.timetable.dto.ClassTime;
import vn.botnhacviec.timetable.service.TimetableQuestionDialogue;
import vn.botnhacviec.timetable.service.TimetableService;
import vn.botnhacviec.timetable.utils.TimetableView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.timetable.constants.TimetablePatterns.*;

@Service
public class TimetableQuestionDialogueImpl implements TimetableQuestionDialogue {

    private final TimetableService timetable;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public TimetableQuestionDialogueImpl(TimetableService timetable, FeatureContextService contexts, WhenReader when) {
        this.timetable = timetable;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        boolean none = timetable.all(message.userId()).isEmpty();
        if (LIST.matcher(said).matches()) return Optional.of(list(message));
        Matcher day = DAY_QUERY.matcher(said);
        if (day.matches()) {
            var date = when.date(message.original(day, day.group(1) != null ? 1 : 2), message.now());
            if (date.isPresent()) return Optional.of(none
                    ? FeatureResult.of(TimetableCodes.SLOT_QUERY).with(ResultFields.DATE, date.get()).say(TimetableMessages.NOTHING)
                    : day(message, date.get()));
        }
        if (none) return Optional.empty();
        Matcher week = WEEK_QUERY.matcher(said);
        if (week.matches()) return Optional.of(week(message, week.group(1).equals(TimetableWords.SAU)));
        return about(message).or(() -> context == null ? Optional.empty() : more(message, context));
    }

    private Optional<FeatureResult> about(FeatureMessage message) {
        String said = message.folded();
        Matcher off = OFF_QUERY.matcher(said);
        if (off.matches()) return when.date(message.original(off, 1), message.now()).map(d -> day(message, d));
        Matcher left = WEEK_LEFT.matcher(said);
        if (left.matches()) return Optional.of(left(message, left.group(1) == null ? null : message.original(left, 1)));
        Matcher next = NEXT.matcher(said);
        if (next.matches()) return known(message, message.original(next, 1)).map(title -> next(message, title));
        Matcher which = WHICH_DAY.matcher(said);
        if (which.matches()) return known(message, message.original(which, which.group(1) != null ? 1 : 2)).map(title -> days(message, title));
        Matcher free = FREE.matcher(said);
        if (!free.matches()) return Optional.empty();
        return when.date(message.original(free, 1), message.now()).map(d -> free(message, d));
    }

    private Optional<FeatureResult> more(FeatureMessage message, FeatureContext context) {
        if (WHERE.matcher(message.folded()).matches()) return Optional.of(where(message, context));
        Matcher then = THEN_DAY.matcher(message.folded());
        return then.matches() ? when.date(message.original(then, 1), message.now()).map(d -> day(message, d)) : Optional.empty();
    }

    private Optional<String> known(FeatureMessage message, String mention) {
        return ItemWords.find(timetable.all(message.userId()), TimetableSlot::getTitle, mention).map(TimetableSlot::getTitle);
    }

    // ------------------------------------------------------------------ câu trả lời

    private static String name(LocalDate day) {
        return VnFormat.dayName(day.getDayOfWeek()) + " " + TimetableView.DAY.format(day);
    }

    private FeatureResult query(FeatureMessage message, String step, String value) {
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, step, value);
        return FeatureResult.of(TimetableCodes.SLOT_QUERY);
    }

    private FeatureResult day(FeatureMessage message, LocalDate day) {
        var classes = timetable.on(message.userId(), day);
        return query(message, TimetableConstants.ASKED_STEP, day.toString()).with(ResultFields.DATE, day)
                .with(ResultFields.DAY, TimetableConstants.DAY_CODES.get(day.getDayOfWeek().getValue() - 1))
                .say(classes.isEmpty() ? TimetableMessages.DAY_NONE.formatted(name(day))
                        : TimetableMessages.DAY.formatted(name(day), TimetableView.times(classes)));
    }

    private FeatureResult list(FeatureMessage message) {
        var slots = timetable.all(message.userId());
        if (slots.isEmpty()) return FeatureResult.of(TimetableCodes.SLOT_LIST).say(TimetableMessages.NOTHING);
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, "", slots.getFirst().getTitle());
        var text = new StringBuilder();
        DayOfWeek shown = null;
        for (var s : slots) {
            if (s.getDay() != shown) text.append(TimetableMessages.LIST_DAY.formatted(VnFormat.dayName(s.getDay())));
            shown = s.getDay();
            text.append(TimetableMessages.LIST_SLOT.formatted(VnFormat.time(s.getStartTime()), s.getTitle(), TimetableView.place(s.getPlace())));
        }
        return FeatureResult.of(TimetableCodes.SLOT_LIST).say(TimetableMessages.LIST.formatted(text));
    }

    private FeatureResult week(FeatureMessage message, boolean next) {
        LocalDate monday = message.today().with(DayOfWeek.MONDAY).plusWeeks(next ? 1 : 0);
        var text = new StringBuilder();
        for (int i = 0; i < TimetableConstants.DAYS_IN_WEEK; i++) {
            var classes = timetable.on(message.userId(), monday.plusDays(i));
            if (!classes.isEmpty()) text.append(TimetableMessages.LIST_DAY.formatted(name(monday.plusDays(i)))).append(TimetableView.times(classes));
        }
        return query(message, "", "").with(ResultFields.WEEK, next ? "next" : "this")
                .say(text.isEmpty() ? TimetableMessages.WEEK_NONE : TimetableMessages.LIST.formatted(text));
    }

    /** subject null là mọi môn. */
    private FeatureResult left(FeatureMessage message, String subject) {
        String title = subject == null ? null : known(message, subject).orElse(subject);
        var classes = new ArrayList<ClassTime>();
        for (LocalDate d = message.today(); !d.isAfter(message.today()
                .with(DayOfWeek.SUNDAY)); d = d.plusDays(1)) for (var c : timetable.on(message.userId(), d))
            if ((title == null || c.title().equals(title)) && c.start().isAfter(message.now())) classes.add(c);
        var text = new StringBuilder();
        for (var c : classes) text.append(TimetableMessages.LIST_SLOT.formatted(VnFormat.when(c.start(), message.today()), c.title(),
                TimetableView.place(c.place())));
        return query(message, "", title == null ? "" : title).with(ResultFields.SUBJECT, title)
                .say(TimetableMessages.REMAINING.formatted(classes.size(), title == null ? "" : title, text));
    }

    private FeatureResult next(FeatureMessage message, String title) {
        var found = timetable.next(message.userId(), title, message.today(), message.now().toLocalTime());
        return query(message, "", title).with(ResultFields.SUBJECT, title)
                .say(found.map(c -> TimetableMessages.NEXT.formatted(title, VnFormat.when(c.start(), message.today()),
                TimetableView.place(c.place())))
                .orElse(TimetableMessages.NEXT_NONE.formatted(title)));
    }

    private FeatureResult days(FeatureMessage message, String title) {
        return query(message, "", title).with(ResultFields.SUBJECT, title)
                .say(TimetableMessages.WHICH_DAYS.formatted(title, TimetableView.lines(timetable.named(message.userId(), title))));
    }

    private FeatureResult where(FeatureMessage message, FeatureContext context) {
        List<ClassTime> classes = context.at(TimetableConstants.ASKED_STEP) ? timetable.on(message.userId(), LocalDate.parse(context.value()))
                : timetable.next(message.userId(), context.value().isEmpty() ? null
                        : context.value(), message.today(), message.now().toLocalTime()).map(List::of).orElse(List.of());
        var result = FeatureResult.of(TimetableCodes.SLOT_QUERY).with(ResultFields.FIELD, "place");
        if (classes.isEmpty()) return result.say(TimetableMessages.WEEK_NONE);
        var lines = classes.stream().map(c -> c.place() == null ? TimetableMessages.PLACE_UNKNOWN.formatted(c.title())
                : TimetableMessages.PLACE.formatted(c.title(), c.place())).toList();
        return result.say(String.join("\n", lines));
    }

    /** Khoảng trống giữa các buổi, coi mỗi buổi khoảng hai tiếng. */
    private FeatureResult free(FeatureMessage message, LocalDate day) {
        var classes = timetable.on(message.userId(), day);
        var result = query(message, TimetableConstants.ASKED_STEP, day.toString()).with(ResultFields.FREE, true)
                .with(ResultFields.DAY, TimetableConstants.DAY_CODES.get(day.getDayOfWeek().getValue() - 1));
        if (classes.isEmpty()) return result.say(TimetableMessages.FREE_ALL.formatted(name(day)));
        var ranges = new ArrayList<String>();
        LocalTime from = TimetableConstants.DAY_STARTS;
        for (var c : classes) {
            if (c.at().isAfter(from)) ranges.add(TimetableMessages.FREE_RANGE.formatted(VnFormat.time(from), VnFormat.time(c.at())));
            LocalTime end = c.at().plusHours(TimetableConstants.CLASS_HOURS);
            from = end.isBefore(c.at()) ? LocalTime.MAX : end;
        }
        if (from.isBefore(TimetableConstants.DAY_ENDS)) ranges.add(TimetableMessages.FREE_RANGE.formatted(VnFormat.time(from),
                VnFormat.time(TimetableConstants.DAY_ENDS)));
        return result.say(TimetableMessages.FREE.formatted(name(day), String.join(", ", ranges))
                + TimetableMessages.FREE_NOTE.formatted(TimetableConstants.CLASS_HOURS));
    }
}
