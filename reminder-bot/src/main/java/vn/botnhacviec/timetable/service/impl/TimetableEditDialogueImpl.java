package vn.botnhacviec.timetable.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.constants.WhenPatterns;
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
import vn.botnhacviec.timetable.service.TimetableEditDialogue;
import vn.botnhacviec.timetable.service.TimetableService;
import vn.botnhacviec.timetable.utils.TimetableView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.IsoFields;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;

import static vn.botnhacviec.timetable.constants.TimetablePatterns.*;

@Service
public class TimetableEditDialogueImpl implements TimetableEditDialogue {

    private final TimetableService timetable;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public TimetableEditDialogueImpl(TimetableService timetable, FeatureContextService contexts, WhenReader when) {
        this.timetable = timetable;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        if (CLEAR.matcher(said).matches()) return Optional.of(askClear(message));
        if (context != null && context.at(TimetableConstants.CLEAR_STEP)) return confirmClear(message);
        if (timetable.all(message.userId()).isEmpty()) return Optional.empty();
        var off = dayOff(message, context).or(() -> makeUp(message));
        if (off.isPresent()) return off;
        var remove = REMOVE.matcher(said);
        if (remove.matches()) {
            var title = known(message, message.original(remove, remove.group(1) != null ? 1 : 2));
            if (title.isPresent()) return Optional.of(removed(message, title.get(), TimetableMessages.REMOVED, TimetableCodes.SLOT_REMOVE));
        }
        return context == null || context.value().isEmpty() || timetable.named(message.userId(), context.value()).isEmpty()
                ? Optional.empty() : edit(message, context.value());
    }

    private Optional<String> known(FeatureMessage message, String mention) {
        return ItemWords.find(timetable.all(message.userId()), TimetableSlot::getTitle, mention).map(TimetableSlot::getTitle);
    }

    // ------------------------------------------------------------------ chỉnh môn đang nói tới

    private Optional<FeatureResult> edit(FeatureMessage message, String title) {
        String said = message.folded();
        if (SAVE.matcher(said).matches()) return Optional.of(FeatureResult.of(TimetableCodes.SLOT_SAVE).with(ResultFields.SUBJECT, title)
                .say(TimetableMessages.SAVED));
        if (NOT_SURE.matcher(said).matches()) return Optional.of(removed(message, title, TimetableMessages.DROPPED, TimetableCodes.NONE));
        if (ENDS_ABOUT.matcher(said).matches()) return Optional.of(FeatureResult.ask(TimetableMessages.ASK_UNTIL).with(ResultFields.SUBJECT, title));
        if (ONLINE.matcher(said).matches()) return Optional.of(set(message, title, s -> s.setPlace(TimetableMessages.ONLINE))
                .with(ResultFields.PLACE, "online"));
        if (EVERY_TWO_WEEKS.matcher(said).matches()) return Optional.of(set(message, title, s -> s.setEveryWeeks(2)).with(ResultFields.EVERY, "2w"));
        Matcher before = BEFORE.matcher(said);
        if (before.matches()) {
            int minutes = Math.min(Integer.parseInt(before.group(1)), TimetableConstants.MAX_BEFORE_MINUTES);
            return Optional.of(set(message, title, s -> s.setBeforeMinutes(minutes)).with(ResultFields.BEFORE, minutes));
        }
        Matcher until = UNTIL.matcher(said);
        if (until.matches()) return when.date(until.group(1), message.now())
                .map(day -> set(message, title, s -> s.setUntilOn(day)).with(ResultFields.UNTIL, day));
        Matcher parity = PARITY.matcher(said);
        if (parity.matches()) return Optional.of(parity(message, title, parity.group(1).equals(TimetableWords.CHAN)));
        Matcher teacher = TEACHER.matcher(said);
        if (teacher.matches()) return Optional.of(set(message, title, s -> s.setNote(message.text())).with(ResultFields.NOTE, message.original(teacher, 1)));
        return time(message, title).or(() -> place(message, title));
    }

    private Optional<FeatureResult> time(FeatureMessage message, String title) {
        Matcher forGood = CHANGE_FOR_GOOD.matcher(message.folded());
        Matcher correct = CORRECT_TIME.matcher(message.folded());
        if (!forGood.matches() && !correct.matches() && !WhenPatterns.CLOCK.matcher(message.folded()).matches()) return Optional.empty();
        return when.time(message.text(), message.now())
                .map(at -> set(message, title, s -> s.setStartTime(at)).with(ResultFields.TIME, at)
                .with(ResultFields.FROM, forGood.matches() ? "next" : null));
    }

    private Optional<FeatureResult> place(FeatureMessage message, String title) {
        Matcher place = NEW_PLACE.matcher(message.folded());
        if (!place.matches()) return Optional.empty();
        String to = message.original(place, place.group(1) != null ? 1 : 2);
        return Optional.of(set(message, title, s -> s.setPlace(to)).with(ResultFields.PLACE, to));
    }

    /** Tuần chẵn, lẻ tính theo số tuần trong năm. */
    private FeatureResult parity(FeatureMessage message, String title, boolean even) {
        int week = message.today().get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        LocalDate monday = message.today().with(DayOfWeek.MONDAY);
        LocalDate from = week % 2 == 0 == even ? monday : monday.plusWeeks(1);
        return set(message, title, s -> {
            s.setEveryWeeks(2);
            s.setFromOn(from);
        }).with(ResultFields.WEEK, even ? "even" : "odd");
    }

    private FeatureResult set(FeatureMessage message, String title, Consumer<TimetableSlot> change) {
        timetable.change(message.userId(), title, change);
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, "", title);
        return FeatureResult.of(TimetableCodes.SLOT_SET).with(ResultFields.SUBJECT, title)
                .say(TimetableMessages.CHANGED.formatted(TimetableView.lines(timetable.named(message.userId(), title))));
    }

    private FeatureResult removed(FeatureMessage message, String title, String text, String action) {
        timetable.remove(message.userId(), title);
        contexts.close(message.accountId());
        return FeatureResult.of(action).with(ResultFields.SUBJECT, title).say(text.formatted(title));
    }

    private FeatureResult askClear(FeatureMessage message) {
        int count = timetable.all(message.userId()).size();
        if (count == 0) return FeatureResult.ask(TimetableMessages.NOTHING);
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, TimetableConstants.CLEAR_STEP, "");
        return FeatureResult.ask(TimetableMessages.ASK_CLEAR.formatted(count));
    }

    private Optional<FeatureResult> confirmClear(FeatureMessage message) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.close(message.accountId());
        if (!yes) return Optional.of(FeatureResult.of(TimetableCodes.NONE).say(TimetableMessages.KEPT));
        timetable.clear(message.userId());
        return Optional.of(FeatureResult.of(TimetableCodes.SLOT_CLEAR).say(TimetableMessages.CLEARED));
    }

    // ------------------------------------------------------------------ nghỉ, học bù

    private Optional<FeatureResult> dayOff(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        Matcher range = OFF_RANGE.matcher(said);
        if (range.matches()) {
            var from = when.date(range.group(1), message.now());
            var to = when.date(range.group(2), message.now());
            if (from.isPresent() && to.isPresent()) return Optional.of(skip(message, null, from.get(), to.get())
                    .with(ResultFields.FROM, from.get()).with(ResultFields.TO, to.get()));
        }
        Matcher subject = OFF_SUBJECT.matcher(said);
        if (subject.matches()) {
            var title = known(message, message.original(subject, 1));
            if (title.isPresent()) return Optional.of(offSubject(message, title.get(), subject.group(2)));
        }
        Matcher off = OFF_DAY.matcher(said);
        if (off.matches()) {
            var day = when.date(off.group(1) != null ? message.original(off, 1) : message.original(off, 2), message.now());
            if (day.isPresent()) return Optional.of(skip(message, null, day.get(), day.get()).with(ResultFields.DATE, day.get()));
        }
        if (context != null && UNSKIP.matcher(said).matches()) return Optional.of(unskip(message));
        if (context == null || !context.at(TimetableConstants.SKIPPED_STEP)) return Optional.empty();
        Matcher wrong = WRONG_DAY.matcher(said);
        var day = wrong.matches() ? when.date(message.original(wrong, 1), message.now()) : Optional.<LocalDate>empty();
        if (day.isEmpty()) return Optional.empty();
        timetable.undoSkip(message.userId());
        return Optional.of(skip(message, null, day.get(), day.get()).with(ResultFields.DATE, day.get()));
    }

    private FeatureResult unskip(FeatureMessage message) {
        boolean undone = timetable.undoSkip(message.userId());
        return FeatureResult.of(TimetableCodes.SLOT_UNSKIP).say(undone ? TimetableMessages.UNSKIPPED : TimetableMessages.NOT_SKIPPED);
    }

    private FeatureResult offSubject(FeatureMessage message, String title, String span) {
        LocalDate monday = message.today().with(DayOfWeek.MONDAY);
        if (span.startsWith(TimetableWords.TUAN)) {
            LocalDate start = span.endsWith(TimetableWords.SAU) ? monday.plusWeeks(1) : monday;
            return skip(message, title, start, start.plusDays(6));
        }
        LocalDate day = when.date(span, message.now()).orElse(message.today());
        return skip(message, title, day, day);
    }

    private FeatureResult skip(FeatureMessage message, String title, LocalDate from, LocalDate to) {
        timetable.skip(message.userId(), title, from, to);
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, TimetableConstants.SKIPPED_STEP, title == null ? "" : title);
        String span = from.equals(to) ? VnFormat.dayName(from.getDayOfWeek()) + " " + TimetableView.DAY.format(from)
                : TimetableMessages.SKIPPED_RANGE.formatted(TimetableView.DAY.format(from), TimetableView.DAY.format(to));
        return FeatureResult.of(TimetableCodes.SLOT_SKIP).with(ResultFields.SUBJECT, title)
                .say(TimetableMessages.SKIPPED.formatted(span, title == null ? "" : TimetableMessages.OF_SUBJECT.formatted(title)));
    }

    private Optional<FeatureResult> makeUp(FeatureMessage message) {
        Matcher makeUp = MAKE_UP.matcher(message.folded());
        if (makeUp.matches()) {
            String rest = message.original(makeUp, 1);
            var title = known(message, when.withoutDate(when.withoutTime(rest)));
            var day = when.date(rest, message.now());
            var at = when.time(rest, message.now());
            if (title.isPresent() && day.isPresent() && at.isPresent()) return Optional.of(once(message, title.get(), day.get(), at.get())
                    .with(ResultFields.DATE, day.get()));
        }
        Matcher move = MOVE_ONCE.matcher(message.folded());
        if (!move.matches()) return Optional.empty();
        var title = known(message, message.original(move, 2));
        var at = when.time(message.original(move, 3), message.now());
        if (title.isEmpty() || at.isEmpty()) return Optional.empty();
        LocalDate day = when.date(message.original(move, 1), message.now())
                .orElseGet(() -> timetable.next(message.userId(), title.get(), message.today(), message.now().toLocalTime())
                        .map(c -> c.day()).orElse(message.today()));
        return Optional.of(once(message, title.get(), day, at.get()));
    }

    private FeatureResult once(FeatureMessage message, String title, LocalDate day, LocalTime at) {
        timetable.once(message.userId(), title, day, at);
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, "", title);
        int before = timetable.named(message.userId(), title).stream().mapToInt(TimetableSlot::getBeforeMinutes).findFirst()
                .orElse(TimetableConstants.BEFORE_MINUTES);
        return FeatureResult.of(TimetableCodes.SLOT_ONCE).with(ResultFields.SUBJECT, title).with(ResultFields.TIME, at)
                .say(TimetableMessages.ONCE.formatted(title, VnFormat.when(day.atTime(at), message.today()), VnFormat.duration(before)));
    }
}
