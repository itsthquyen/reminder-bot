package vn.botnhacviec.timetable.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.timetable.constants.SlotKind;
import vn.botnhacviec.timetable.constants.TimetableCodes;
import vn.botnhacviec.timetable.constants.TimetableConstants;
import vn.botnhacviec.timetable.constants.TimetableMessages;
import vn.botnhacviec.timetable.domain.TimetableSlot;
import vn.botnhacviec.timetable.dto.SlotDraft;
import vn.botnhacviec.timetable.service.SlotReader;
import vn.botnhacviec.timetable.service.TimetableEditDialogue;
import vn.botnhacviec.timetable.service.TimetableQuestionDialogue;
import vn.botnhacviec.timetable.service.TimetableService;
import vn.botnhacviec.timetable.service.TimetableShiftDialogue;
import vn.botnhacviec.timetable.utils.SubjectText;
import vn.botnhacviec.timetable.utils.TimetableView;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static vn.botnhacviec.timetable.constants.TimetablePatterns.*;

/** “2-4-6 học Toán 7h30 phòng A2”, “mai học gì”, “tuần này mình làm ca sáng”. */
@Service
public class TimetableHandlerImpl implements FeatureHandler {

    private final TimetableService timetable;
    private final TimetableEditDialogue edits;
    private final TimetableQuestionDialogue questions;
    private final TimetableShiftDialogue shifts;
    private final SlotReader reader;
    private final WhenReader when;
    private final FeatureContextService contexts;

    public TimetableHandlerImpl(TimetableService timetable, TimetableEditDialogue edits, TimetableQuestionDialogue questions, TimetableShiftDialogue shifts,
                                SlotReader reader, WhenReader when, FeatureContextService contexts) {
        this.timetable = timetable;
        this.edits = edits;
        this.questions = questions;
        this.shifts = shifts;
        this.reader = reader;
        this.when = when;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.TIMETABLE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        return shifts.answer(message, null).or(() -> declare(message, false)).or(() -> edits.answer(message, null)).or(() -> questions.answer(message, null));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(TimetableConstants.SHIFT_STEP)) return shifts.answer(message, context);
        return together(message, context).or(() -> declare(message, ADD.matcher(message.folded()).matches()))
                .or(() -> edits.answer(message, context)).or(() -> questions.answer(message, context));
    }

    private Optional<FeatureResult> declare(FeatureMessage message, boolean adding) {
        String said = message.folded();
        if (NOT_A_CLASS.matcher(said).matches() || message.question() || !adding && !CLASS_WORDS.matcher(said).matches()
                || MoneyWordsReader.first(message.text()).isPresent()) return Optional.empty();
        var drafts = reader.read(message.text(), message.now());
        return drafts.isEmpty() ? Optional.empty() : Optional.of(add(message, drafts));
    }

    /** “thêm Lý cùng giờ đó hôm thứ 5”, “Lý thì thứ 3, Hóa thì thứ 5, đều 14h”. */
    private Optional<FeatureResult> together(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        var same = SAME_TIME.matcher(said);
        var current = timetable.named(message.userId(), context.value());
        if (same.matches() && !current.isEmpty())
            return Optional.of(add(message, List.of(new SlotDraft(SubjectText.clean(message.original(same, 1)), reader.days(same.group(2)),
                    current.getFirst().getStartTime(), null))));
        var all = ALL_AT.matcher(said);
        var at = all.matches() ? when.time(message.original(all, 2), message.now()) : Optional.<LocalTime>empty();
        if (at.isEmpty()) return Optional.empty();
        var drafts = new ArrayList<SlotDraft>();
        for (String part : COMMA.split(message.original(all, 1))) {
            var days = reader.days(part);
            var each = EACH_DAY.matcher(ChatLanguage.fold(part));
            if (days.isEmpty() || !each.find()) return Optional.empty();
            drafts.add(new SlotDraft(SubjectText.clean(part.strip().substring(each.start(1), each.end(1))), days, at.get(), null));
        }
        return Optional.of(add(message, drafts));
    }

    private FeatureResult add(FeatureMessage message, List<SlotDraft> drafts) {
        var added = new ArrayList<TimetableSlot>();
        for (var draft : drafts) {
            var saved = timetable.add(message.userId(), SlotKind.CLASS, draft, message.today(), null);
            if (saved.isEmpty()) return FeatureResult.ask(TimetableMessages.LIMIT.formatted(TimetableConstants.MAX_SLOTS));
            added.addAll(saved);
        }
        contexts.open(message.accountId(), kind(), "", drafts.getLast().title());
        var first = drafts.getFirst();
        return FeatureResult.of(TimetableCodes.SLOT_ADD).with(ResultFields.SUBJECT, drafts.stream().map(SlotDraft::title).collect(Collectors.joining(",")))
                .with(ResultFields.DAY, first.days().stream().map(d -> TimetableConstants.DAY_CODES.get(d.getValue() - 1)).collect(Collectors.joining(",")))
                .with(ResultFields.TIME, first.at()).with(ResultFields.PLACE, first.place())
                .say(TimetableMessages.ADDED.formatted(TimetableView.lines(added), VnFormat.duration(added.getFirst().getBeforeMinutes())));
    }
}
