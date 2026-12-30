package vn.botnhacviec.nag.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.ProposedReminder;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.IntentBoundary;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.nag.constants.NagCodes;
import vn.botnhacviec.nag.constants.NagConstants;
import vn.botnhacviec.nag.constants.NagMessages;
import vn.botnhacviec.nag.constants.NagWords;
import vn.botnhacviec.nag.dto.Nag;
import vn.botnhacviec.nag.dto.NagSetting;
import vn.botnhacviec.nag.service.NagService;
import vn.botnhacviec.nag.service.ReminderCareDialogue;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static vn.botnhacviec.nag.constants.NagPatterns.*;

/** “Nhắc dai uống thuốc 8h tối”, “nhắc tới khi xong”, và câu trả lời khi đang bị nhắc. */
@Service
public class NagHandlerImpl implements FeatureHandler {

    private static final String ASK_MINUTES = "ASK_MINUTES";

    private final NagService nags;
    private final ReminderService reminders;
    private final VietnameseTimeParser parser;
    private final ConversationMemoryService memory;
    private final FeatureContextService contexts;
    private final ConversationFocusService focus;

    private final ReminderCareDialogue care;

    public NagHandlerImpl(NagService nags, ReminderService reminders, VietnameseTimeParser parser,
                          ConversationMemoryService memory, FeatureContextService contexts, ConversationFocusService focus,
                          ReminderCareDialogue care) {
        this.care = care;
        this.nags = nags;
        this.reminders = reminders;
        this.parser = parser;
        this.memory = memory;
        this.contexts = contexts;
        this.focus = focus;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.NAG;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        var cared = care.say(message);
        if (cared.isPresent()) return cared;
        String said = message.folded();
        if (NOT_A_REQUEST.matcher(said).matches()) return Optional.empty();
        var ordinal=IntentBoundary.ORDINAL.matcher(said);
        if(ordinal.matches()) {
            var list=reminders.upcoming(message.userId()).stream().sorted(Comparator.comparing(Reminder::getId)).toList();
            int index=ordinal.group(1).equals(NagWords.CUOI)?list.size()-1:ItemWords.ordinal(said,list.size());
            int every=Integer.parseInt(ordinal.group(2));
            if(index<0 || index>=list.size() || every<1) return Optional.of(FeatureResult.ask(NagMessages.WHICH));
            return Optional.of(enable(message,List.of(list.get(index)),every,null));
        }
        var answered = nags.ringing(message.userId()).flatMap(nag -> reminders.any(message.userId(), nag.reminderId()).flatMap(r -> answer(message, nag, r)));
        if (answered.isPresent()) return answered;
        return setting(message).or(() -> status(message)).or(() -> off(message)).or(() -> on(message));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var timed=ADD_TIMED.matcher(message.folded());
        if(!message.question() && timed.matches() && !HAS_INSIST.matcher(message.folded()).matches()) {
            var parsed=parser.parse(ChatLanguage.reminder(message.original(timed,1)),message.now());
            if(parsed.ok() && !parsed.timeDefaulted()) {
                return Optional.of(switch(reminders.create(message.context(),parsed,message.raw())) {
                    case ReminderService.CreateOutcome.LimitReached limit -> FeatureResult.ask(limit.reason());
                    case ReminderService.CreateOutcome.Created created -> {
                        var reminder=created.reminder();
                        memory.touchedReminder(message.accountId(),reminder.getId());
                        yield FeatureResult.of(NagCodes.REMINDER_ADD).with(ResultFields.ITEM,reminder.getContent())
                                .say(ADDED_TIMED.formatted(reminder.getContent(),VnFormat.when(parsed.eventAt(),message.today())));
                    }
                });
            }
        }
        var every = EVERY_ONLY.matcher(message.folded());
        if (every.matches() && !context.value().isEmpty()) return byId(message, context.value())
                .map(r -> enable(message, List.of(r), Integer.valueOf(every.group(1)), null));
        if (!context.at(ASK_MINUTES)) return Optional.empty();
        var snooze = SNOOZE.matcher(message.folded());
        return snooze.matches() ? byId(message, context.value()).map(r -> snooze(message, r, Integer.parseInt(snooze.group(1)))) : Optional.empty();
    }

    // ------------------------------------------------------------------ đang bị nhắc

    private Optional<FeatureResult> answer(FeatureMessage message, Nag nag, Reminder reminder) {
        String said = message.folded();
        String item = reminder.getContent();
        var done = DONE_ITEM.matcher(said);
        if (DONE.matcher(said).matches() || done.matches() && mentions(item, done.group(1))) return Optional.of(finish(message, reminder));
        var snooze = SNOOZE.matcher(said);
        if (snooze.matches()) return Optional.of(snooze(message, reminder, Integer.parseInt(snooze.group(1))));
        if (SNOOZE_VAGUE.matcher(said).matches()) return Optional.of(snooze(message, reminder, NagConstants.VAGUE_SNOOZE_MINUTES));
        if (NOT_DONE.matcher(said).matches()) {
            contexts.open(message.accountId(), kind(), ASK_MINUTES, String.valueOf(reminder.getId()));
            return Optional.of(FeatureResult.ask(NagMessages.ASK_HOW_LONG.formatted(item)).with(ResultFields.ITEM, item));
        }
        if (ANNOYED.matcher(said).matches()) return Optional.of(FeatureResult.ask(NagMessages.ASK_DONE.formatted(item)).with(ResultFields.ITEM, item));
        if (TOO_OFTEN.matcher(said).matches()) {
            contexts.open(message.accountId(), kind(), "", String.valueOf(reminder.getId()));
            return Optional.of(FeatureResult.ask(NagMessages.ASK_LESS.formatted(item, VnFormat.duration(nag.everyMinutes()))).with(ResultFields.ITEM, item));
        }
        if (TURN_OFF.matcher(said).matches()) return Optional.of(disable(message, reminder));
        if (TOMORROW.matcher(said).matches()) return Optional.of(tomorrow(message, reminder));
        var drop = DROP_TODAY.matcher(said);
        if (!drop.matches() || !mentions(item, drop.group(1))) return Optional.empty();
        reminders.act(message.context().user(), reminder.getId(), ReminderService.Action.CANCEL);
        return Optional.of(FeatureResult.of(NagCodes.REMINDER_CANCEL).with(ResultFields.ITEM, item).say(NagMessages.OFF.formatted(item)));
    }

    private FeatureResult finish(FeatureMessage message, Reminder reminder) {
        reminders.act(message.context().user(), reminder.getId(), ReminderService.Action.DONE);
        nags.stopRinging(reminder.getId());
        memory.answered(message.accountId(), reminder.getId());
        return FeatureResult.of(NagCodes.NAG_DONE).with(ResultFields.ITEM, reminder.getContent()).say(NagMessages.DONE.formatted(reminder.getContent()));
    }

    private FeatureResult snooze(FeatureMessage message, Reminder reminder, int minutes) {
        nags.snooze(reminder.getId(), minutes);
        contexts.open(message.accountId(), kind(), "", String.valueOf(reminder.getId()));
        return FeatureResult.of(NagCodes.NAG_SNOOZE).with(ResultFields.ITEM, reminder.getContent()).with(ResultFields.MINUTES, minutes)
                .say(NagMessages.SNOOZED.formatted(VnFormat.duration(minutes), reminder.getContent()));
    }

    private FeatureResult tomorrow(FeatureMessage message, Reminder reminder) {
        LocalDateTime at = message.today().plusDays(1).atTime(LocalDateTime.ofInstant(reminder.getEventAt(), message.context().user().zone()).toLocalTime());
        reminders.act(message.context().user(), reminder.getId(), ReminderService.Action.TOMORROW);
        return FeatureResult.of(NagCodes.REMINDER_MOVE).with(ResultFields.ITEM, reminder.getContent()).with(ResultFields.DATE, at.toLocalDate())
                .say(NagMessages.SNOOZED_TO.formatted(VnFormat.when(at, message.today()), reminder.getContent()));
    }

    // ------------------------------------------------------------------ lựa chọn chung

    private Optional<FeatureResult> setting(FeatureMessage message) {
        String said = message.folded();
        NagSetting old = nags.setting(message.userId());
        NagSetting changed = null;
        var result = FeatureResult.of(NagCodes.NAG_DEFAULT);
        var minutes = DEFAULT_MINUTES.matcher(said);
        if (DEFAULT_ON.matcher(said).matches()) {
            changed = new NagSetting(true, old.everyMinutes(), old.quietNight());
            result = result.with(ResultFields.ON, true).say(NagMessages.DEFAULT_ON.formatted(VnFormat.duration(old.everyMinutes())));
        } else if (DEFAULT_OFF.matcher(said).matches()) {
            changed = new NagSetting(false, old.everyMinutes(), old.quietNight());
            result = result.with(ResultFields.ON, false).say(NagMessages.DEFAULT_OFF);
        } else if (QUIET_NIGHT.matcher(said).matches()) {
            changed = new NagSetting(old.enabled(), old.everyMinutes(), true);
            result = result.with(ResultFields.QUIET, true).say(NagMessages.QUIET_NIGHT);
        } else if (minutes.matches()) {
            int every = Math.clamp(Integer.parseInt(minutes.group(1)), NagConstants.MIN_MINUTES, NagConstants.MAX_MINUTES);
            changed = new NagSetting(old.enabled(), every, old.quietNight());
            result = result.with(ResultFields.EVERY, every).say(NagMessages.DEFAULT_MINUTES.formatted(VnFormat.duration(every)));
        }
        if (changed == null) return Optional.empty();
        nags.saveSetting(message.userId(), changed);
        return Optional.of(result);
    }

    private Optional<FeatureResult> status(FeatureMessage message) {
        if (!STATUS.matcher(message.folded()).matches()) return Optional.empty();
        var text = new StringBuilder(NagMessages.LIST);
        var names = new ArrayList<String>();
        for (var nag : nags.all(message.userId())) reminders.any(message.userId(), nag.reminderId()).ifPresent(r -> {
            names.add(r.getContent());
            text.append(NagMessages.LIST_LINE.formatted(r.getContent(), VnFormat.duration(nag.everyMinutes())));
            if (nag.sentCount() > 0) text.append(NagMessages.LIST_COUNT.formatted(nag.sentCount()));
        });
        return Optional.of(FeatureResult.of(NagCodes.NAG_STATUS).with(ResultFields.ITEM, String.join(",", names))
                .say(names.isEmpty() ? NagMessages.NONE_ON : text.toString()));
    }

    // ------------------------------------------------------------------ bật, tắt

    private Optional<FeatureResult> off(FeatureMessage message) {
        if (!TURN_OFF.matcher(message.folded()).matches()) return Optional.empty();
        // “khỏi nhắc nữa” khi chưa bật nhắc tới khi xong là muốn hủy lịch, để phần lịch xử lý
        return target(message).filter(items -> ABOUT_INSIST.matcher(message.folded()).matches()
                || nags.all(message.userId()).stream().anyMatch(n -> n.reminderId() == items.getFirst().getId()))
                        .map(items -> disable(message, items.getFirst()));
    }

    private FeatureResult disable(FeatureMessage message, Reminder reminder) {
        nags.disable(reminder.getId());
        contexts.open(message.accountId(), kind(), "", String.valueOf(reminder.getId()));
        return FeatureResult.of(NagCodes.NAG_OFF).with(ResultFields.ITEM, reminder.getContent()).say(NagMessages.OFF.formatted(reminder.getContent()));
    }

    private Optional<FeatureResult> on(FeatureMessage message) {
        String said = message.folded();
        boolean insist = HAS_INSIST.matcher(said).matches();
        if (!insist && !TURN_ON.matcher(said).matches() || LATER.matcher(said).matches()) return Optional.empty();
        Integer every = number(EVERY, said);
        Integer max = number(MAX_TIMES, said);
        if (insist && !BOTH.matcher(said).matches() && !ITEM_MENTION.matcher(said).matches()) {
            var created = create(message, max);
            if (created.isPresent()) return created;
        }
        // Bot vừa hỏi “đặt nhắc nhé?” mà người dùng dặn luôn cách nhắc: coi như đồng ý
        var proposed = focus.get(message.accountId(), FocusSlot.PROPOSED_REMINDER, ProposedReminder.class);
        if (proposed != null) {
            focus.clear(message.accountId(), FocusSlot.PROPOSED_REMINDER);
            return Optional.of(save(message, new ParseResult(LocalDateTime.parse(proposed.at()), null, null,
                    TELL_ME.matcher(proposed.task()).replaceFirst(""), false, null), every, max));
        }
        var items = target(message);
        if (items.isEmpty()) return insist ? Optional.of(FeatureResult.ask(NagMessages.WHICH)) : Optional.empty();
        return Optional.of(enable(message, items.get(), every, max));
    }

    /** Câu vừa đặt lịch vừa bật nhắc dai: bỏ cụm nhắc dai rồi đặt như thường. */
    private Optional<FeatureResult> create(FeatureMessage message, Integer max) {
        var phrase = INSIST_PHRASE.matcher(message.folded());
        if (!phrase.find()) return Optional.empty();
        String rest = without(phrase.pattern(), message.text());
        var interval = INTERVAL_PHRASE.matcher(message.folded());
        Integer gap = interval.find() ? Integer.valueOf(interval.group(1) != null ? interval.group(1) : interval.group(2)) : null;
        rest = without(LIMIT_PHRASE, without(INTERVAL_PHRASE, rest));
        String timing = ChatLanguage.fold(rest);
        if (!timing.contains(" ") || !HAS_TIME.matcher(timing).matches()) return Optional.empty();
        var parsed = parser.parse(ChatLanguage.reminder(rest), message.now());
        if (!parsed.ok() || parsed.content().isBlank() || parsed.timeDefaulted() && !parsed.content().contains(" ")) return Optional.empty();
        return Optional.of(save(message, parsed, gap, max));
    }

    /** Bỏ một cụm khỏi câu còn dấu, tìm trên câu bỏ dấu cùng độ dài. */
    private static String without(Pattern phrase, String text) {
        var match = phrase.matcher(ChatLanguage.fold(text));
        return !match.find() ? text : (text.substring(0, match.start()) + " " + text.substring(match.end())).strip().replaceAll("\\s+", " ");
    }

    private FeatureResult save(FeatureMessage message, ParseResult parsed, Integer every, Integer max) {
        return switch (reminders.create(message.context(), parsed, message.raw())) {
            case ReminderService.CreateOutcome.LimitReached limit -> FeatureResult.ask(limit.reason());
            case ReminderService.CreateOutcome.Created created -> {
                var reminder = created.reminder();
                var nag = nags.enable(message.userId(), reminder.getId(), every, max);
                memory.touchedReminder(message.accountId(), reminder.getId());
                contexts.open(message.accountId(), kind(), "", String.valueOf(reminder.getId()));
                yield FeatureResult.of(NagCodes.NAG_ON).with(ResultFields.ITEM, reminder.getContent()).with(ResultFields.EVERY, nag.everyMinutes())
                        .say(NagMessages.CREATED.formatted(reminder.getContent(), VnFormat.when(parsed.eventAt(), message.today()),
                                VnFormat.duration(nag.everyMinutes()), nag.maxTimes()));
            }
        };
    }

    private FeatureResult enable(FeatureMessage message, List<Reminder> items, Integer every, Integer max) {
        Nag last = null;
        for (var item : items) last = nags.enable(message.userId(), item.getId(), every, max);
        contexts.open(message.accountId(), kind(), "", String.valueOf(items.getLast().getId()));
        String names = items.stream().map(Reminder::getContent).collect(Collectors.joining(","));
        var result = FeatureResult.of(NagCodes.NAG_ON).with(ResultFields.ITEM, names).with(ResultFields.EVERY, last.everyMinutes());
        if (max != null) result = result.with(ResultFields.MAX, max);
        return result.say(NagMessages.ON.formatted(names, VnFormat.duration(last.everyMinutes()), last.maxTimes()));
    }

    /** Lịch được nhắc tới trong câu, hoặc lịch vừa làm. */
    private Optional<List<Reminder>> target(FeatureMessage message) {
        var upcoming = reminders.upcoming(message.userId());
        var newest = upcoming.stream().sorted(Comparator.comparing(Reminder::getId)).toList();
        if (BOTH.matcher(message.folded()).matches() && newest.size() > 1) return Optional.of(newest.subList(newest.size() - 2, newest.size()));
        var named = ITEM_MENTION.matcher(message.folded());
        if (named.matches()) {
            var hit = ItemWords.find(upcoming, Reminder::getContent, named.group(1) != null ? named.group(1) : named.group(2));
            if (hit.isPresent()) return hit.map(List::of);
            String label=named.group(1)!=null?named.group(1):named.group(2);
            if(!label.equals(NagWords.NAY) && !label.equals(NagWords.DO) && ItemWords.ordinal(message.folded(),newest.size())<0)
                return Optional.empty();
        }
        int at = ItemWords.ordinal(message.folded(), newest.size());
        if (at >= 0) return Optional.of(List.of(newest.get(at)));
        Long recent = memory.recent(message.accountId()).reminder();
        return recent == null ? Optional.empty() : reminders.any(message.userId(), recent)
                .filter(r -> r.getStatus() != Reminder.Status.CANCELLED).map(List::of);
    }

    private Optional<Reminder> byId(FeatureMessage message, String id) {
        return id.isEmpty() ? Optional.empty() : reminders.any(message.userId(), Long.parseLong(id));
    }

    private static boolean mentions(String item, String words) {
        return ItemWords.find(List.of(item), i -> i, words).isPresent();
    }

    private static Integer number(Pattern pattern, String said) {
        var match = pattern.matcher(said);
        return match.find() ? Integer.valueOf(match.group(1)) : null;
    }
}
