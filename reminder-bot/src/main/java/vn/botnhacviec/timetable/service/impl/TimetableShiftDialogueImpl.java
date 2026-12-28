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
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.timetable.constants.SlotKind;
import vn.botnhacviec.timetable.constants.TimetableCodes;
import vn.botnhacviec.timetable.constants.TimetableConstants;
import vn.botnhacviec.timetable.constants.TimetableMessages;
import vn.botnhacviec.timetable.constants.TimetableWords;
import vn.botnhacviec.timetable.domain.TimetableSlot;
import vn.botnhacviec.timetable.dto.ClassTime;
import vn.botnhacviec.timetable.dto.SlotDraft;
import vn.botnhacviec.timetable.service.SlotReader;
import vn.botnhacviec.timetable.service.TimetableService;
import vn.botnhacviec.timetable.service.TimetableShiftDialogue;
import vn.botnhacviec.timetable.utils.TimetableView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.timetable.constants.TimetablePatterns.*;

@Service
public class TimetableShiftDialogueImpl implements TimetableShiftDialogue {

    private final TimetableService timetable;
    private final FeatureContextService contexts;
    private final SlotReader reader;
    private final WhenReader when;

    public TimetableShiftDialogueImpl(TimetableService timetable, FeatureContextService contexts, SlotReader reader, WhenReader when) {
        this.timetable = timetable;
        this.contexts = contexts;
        this.reader = reader;
        this.when = when;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        Matcher shift = SHIFT.matcher(said);
        if (SHIFT_WORDS.matcher(said).matches() && shift.find() && !message.question()) return declare(message, message.original(shift, 1));
        if (shifts(message).isEmpty()) return Optional.empty();
        return query(message).or(() -> swap(message)).or(() -> context == null ? Optional.empty() : settings(message));
    }

    private List<TimetableSlot> shifts(FeatureMessage message) {
        return timetable.all(message.userId()).stream().filter(s -> s.getKind() == SlotKind.SHIFT).toList();
    }

    private Optional<FeatureResult> declare(FeatureMessage message, String shift) {
        String said = message.folded();
        var at = when.time(message.text(), message.now())
                .orElse(TimetableConstants.SHIFT_TIMES.getOrDefault(ChatLanguage.fold(shift), TimetableConstants.DEFAULT_SHIFT_TIME));
        var days = new ArrayList<>(List.of(DayOfWeek.values()));
        Matcher off = SHIFT_OFF.matcher(said);
        if (off.find()) days.removeAll(reader.days(off.group(1)));
        Matcher from = SHIFT_FROM.matcher(said);
        if (from.find()) {
            var first = reader.days(from.group(1)).getFirst();
            days.removeIf(d -> d.getValue() < first.getValue());
        }
        boolean thisWeek = said.startsWith(TimetableWords.TUAN_NAY);
        timetable.all(message.userId()).stream().filter(s -> s.getKind() == SlotKind.SHIFT).map(TimetableSlot::getTitle).distinct()
                .forEach(t -> timetable.remove(message.userId(), t));
        LocalDate monday = message.today().with(DayOfWeek.MONDAY);
        var added = timetable.add(message.userId(), SlotKind.SHIFT, new SlotDraft(shift, days, at, null), monday, thisWeek ? monday.plusDays(6) : null);
        if (added.isEmpty()) return Optional.of(FeatureResult.ask(TimetableMessages.LIMIT.formatted(TimetableConstants.MAX_SLOTS)));
        open(message);
        return Optional.of(FeatureResult.of(TimetableCodes.SHIFT_ADD).with(ResultFields.SHIFT, shift).with(ResultFields.TIME, at)
                .say(TimetableMessages.SHIFT_ADDED.formatted(TimetableView.lines(added), VnFormat.duration(added.getFirst().getBeforeMinutes()))));
    }

    private void open(FeatureMessage message) {
        contexts.open(message.accountId(), FeatureKind.TIMETABLE, TimetableConstants.SHIFT_STEP, "");
    }

    private Optional<FeatureResult> query(FeatureMessage message) {
        Matcher ask = SHIFT_QUERY.matcher(message.folded());
        if (!ask.matches()) return Optional.empty();
        String span = message.original(ask, ask.group(1) != null ? 1 : 2);
        open(message);
        if (WEEKEND.matcher(ChatLanguage.fold(span)).matches()) {
            LocalDate saturday = message.today().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            return Optional.of(FeatureResult.of(TimetableCodes.SHIFT_QUERY).with(ResultFields.WEEK, "weekend")
                    .say(day(message, saturday) + "\n" + day(message, saturday.plusDays(1))));
        }
        return when.date(span, message.now()).map(d -> FeatureResult.of(TimetableCodes.SHIFT_QUERY).with(ResultFields.DATE, d).say(day(message, d)));
    }

    private String day(FeatureMessage message, LocalDate day) {
        List<ClassTime> found = timetable.on(message.userId(), day).stream().filter(c -> c.kind() == SlotKind.SHIFT).toList();
        String name = VnFormat.dayName(day.getDayOfWeek()) + " " + TimetableView.DAY.format(day);
        return found.isEmpty() ? TimetableMessages.SHIFT_NONE.formatted(name) : TimetableMessages.SHIFT_DAY.formatted(name, TimetableView.times(found));
    }

    private Optional<FeatureResult> swap(FeatureMessage message) {
        Matcher swap = SHIFT_SWAP.matcher(message.folded());
        if (swap.matches()) {
            var day = when.date(message.original(swap, 1), message.now());
            if (day.isEmpty()) return Optional.empty();
            String shift = message.original(swap, 2);
            String with = swap.group(3) == null ? null : message.original(swap, 3);
            var old = shifts(message).stream().map(TimetableSlot::getTitle).findFirst().orElse(shift);
            timetable.skip(message.userId(), old, day.get(), day.get());
            timetable.once(message.userId(), shift, day.get(),
                    TimetableConstants.SHIFT_TIMES.getOrDefault(ChatLanguage.fold(shift), TimetableConstants.DEFAULT_SHIFT_TIME));
            open(message);
            return Optional.of(FeatureResult.of(TimetableCodes.SHIFT_ONCE).with(ResultFields.DATE, day.get())
                    .with(ResultFields.SHIFT, shift).with(ResultFields.WITH, with)
                    .say(TimetableMessages.SHIFT_SWAPPED.formatted(TimetableView.DAY.format(day.get()), shift, with == null ? ""
                            : TimetableMessages.SHIFT_WITH.formatted(with))));
        }
        Matcher covered = SHIFT_COVERED.matcher(message.folded());
        if (!covered.matches()) return Optional.empty();
        return when.date(message.original(covered, 2), message.now()).map(day -> {
            shifts(message).stream().map(TimetableSlot::getTitle).distinct().forEach(t -> timetable.skip(message.userId(), t, day, day));
            open(message);
            return FeatureResult.of(TimetableCodes.SHIFT_SKIP).with(ResultFields.DATE, day)
                    .say(TimetableMessages.SHIFT_COVERED.formatted(TimetableView.DAY.format(day)));
        });
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        if (SHIFT_ROTATE.matcher(said).matches()) {
            shifts(message).stream().map(TimetableSlot::getTitle).distinct().forEach(t -> timetable.change(message.userId(), t, s -> {
                s.setEveryWeeks(2);
                s.setUntilOn(null);
            }));
            open(message);
            return Optional.of(FeatureResult.of(TimetableCodes.SHIFT_SET).with(ResultFields.EVERY, "2w").say(TimetableMessages.SHIFT_ROTATE));
        }
        Matcher before = WAKE_BEFORE.matcher(said);
        if (!before.matches()) before = BEFORE.matcher(said);
        if (!before.matches()) return Optional.empty();
        int minutes = Math.min(Integer.parseInt(before.group(1)), TimetableConstants.MAX_BEFORE_MINUTES);
        shifts(message).stream().map(TimetableSlot::getTitle).distinct().forEach(t -> timetable.change(message.userId(), t, s -> s.setBeforeMinutes(minutes)));
        open(message);
        return Optional.of(FeatureResult.of(TimetableCodes.SHIFT_SET).with(ResultFields.BEFORE, minutes)
                .say(TimetableMessages.SHIFT_ADDED.formatted(TimetableView.lines(shifts(message)), VnFormat.duration(minutes))));
    }
}
