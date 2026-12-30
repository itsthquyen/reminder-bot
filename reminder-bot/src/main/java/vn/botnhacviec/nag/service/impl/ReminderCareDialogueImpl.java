package vn.botnhacviec.nag.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.nag.constants.NagCodes;
import vn.botnhacviec.nag.service.ReminderCareDialogue;
import vn.botnhacviec.reminder.constants.ReminderCareConstants;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderCareService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.service.ReminderService.CreateOutcome;

import java.time.Period;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;

import static vn.botnhacviec.nag.constants.ReminderCareMessages.*;
import static vn.botnhacviec.nag.constants.ReminderCarePatterns.*;

@Service
public class ReminderCareDialogueImpl implements ReminderCareDialogue {

    private static final List<String> NUMBERS = List.of("", "mot", "hai", "ba", "bon", "nam", "sau");

    private final ReminderService reminders;
    private final ReminderCareService care;
    private final VietnameseTimeParser parser;
    private final ConversationMemoryService memory;

    public ReminderCareDialogueImpl(ReminderService reminders, ReminderCareService care, VietnameseTimeParser parser, ConversationMemoryService memory) {
        this.reminders = reminders;
        this.care = care;
        this.parser = parser;
        this.memory = memory;
    }

    @Override
    public Optional<FeatureResult> say(FeatureMessage message) {
        if (message.question()) return Optional.empty();
        String said = message.folded();
        var first = GAP_FIRST.matcher(said);
        if (first.matches()) return Optional.of(afterDone(message, message.original(first, 3), first.group(1), message.original(first, 2), first.group(2)));
        for (var pattern : List.of(THING_FIRST, EVERY_FROM_DONE)) {
            Matcher m = pattern.matcher(said);
            if (m.matches()) return Optional.of(afterDone(message, message.original(m, 1), m.group(2), message.original(m, 3), m.group(3)));
        }
        var list = TURNS_LIST.matcher(said);
        if (list.matches()) return Optional.of(turns(message, message.original(list, 1), message.original(list, 2), message.original(list, 3)));
        var names = TURNS_NAMES.matcher(said);
        if (names.matches() && NAMES.matcher(message.original(names, 1)).find())
            return Optional.of(turns(message, message.original(names, 2), message.original(names, 1), message.original(names, 3)));
        return TURNS_WITHOUT_TIME.matcher(said).matches() ? Optional.of(FeatureResult.ask(TURNS_NEED_TIME)) : Optional.empty();
    }

    private FeatureResult afterDone(FeatureMessage message, String thing, String count, String unitShown, String unit) {
        int number = NUMBERS.contains(count) ? NUMBERS.indexOf(count) : Integer.parseInt(count);
        Period gap = switch (unit) {
            case "ngay" -> Period.ofDays(number);
            case "tuan" -> Period.ofWeeks(number);
            case "thang" -> Period.ofMonths(number);
            default -> Period.ofYears(number);
        };
        if (gap.isZero()) return FeatureResult.ask(TURNS_BAD_TIME);
        var at = message.today().plus(gap).atTime(ReminderCareConstants.MORNING);
        return create(message, new ParseResult(at, null, null, thing, false, null), r -> {
            care.repeatAfterDone(r, gap);
            return AFTER_DONE.formatted(r.getContent(), VnFormat.when(at, message.today()), number + " " + unitShown);
        });
    }

    private FeatureResult turns(FeatureMessage message, String thing, String people, String when) {
        var names = Arrays.stream(NAMES.split(people)).map(String::strip).filter(n -> !n.isEmpty()).toList();
        if (names.size() < MIN_PEOPLE || names.size() > MAX_PEOPLE
                || names.stream().anyMatch(n -> n.length() > MAX_NAME)) return FeatureResult.ask(TURNS_PEOPLE);
        var parsed = parser.parse(REMIND.formatted(thing, when), message.now());
        if (!parsed.ok() || parsed.recurrence() == null) return FeatureResult.ask(TURNS_BAD_TIME);
        return create(message, parsed, r -> {
            care.takeTurns(r, names);
            return TURNS.formatted(r.getContent(), VnFormat.when(parsed.eventAt(), message.today()), String.join(ARROW, names));
        });
    }

    private FeatureResult create(FeatureMessage message, ParseResult parsed, Function<Reminder, String> finish) {
        return switch (reminders.create(message.context(), parsed, message.raw())) {
            case CreateOutcome.LimitReached limit -> FeatureResult.ask(limit.reason());
            case CreateOutcome.Created created -> {
                Reminder r = created.reminder();
                memory.touchedReminder(message.accountId(), r.getId());
                yield FeatureResult.of(NagCodes.REMINDER_ADD).with(ResultFields.ITEM, r.getContent()).say(finish.apply(r));
            }
        };
    }
}
