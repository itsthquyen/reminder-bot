package vn.botnhacviec.voicereply.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.shopping.service.ShoppingListService;
import vn.botnhacviec.shopping.utils.ShoppingView;
import vn.botnhacviec.voicereply.constants.VoiceCodes;
import vn.botnhacviec.voicereply.constants.VoiceConstants;
import vn.botnhacviec.voicereply.constants.VoiceItem;
import vn.botnhacviec.voicereply.constants.VoiceMessages;
import vn.botnhacviec.voicereply.constants.VoiceMode;
import vn.botnhacviec.voicereply.constants.VoiceWords;
import vn.botnhacviec.voicereply.domain.VoiceSetting;
import vn.botnhacviec.voicereply.service.VoiceReplyService;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;

import static vn.botnhacviec.voicereply.constants.VoicePatterns.*;

/** “Bật giọng nói”, “đọc lịch hôm nay”, “đọc chậm lại”. */
@Service
public class VoiceReplyHandlerImpl implements FeatureHandler {

    private final VoiceReplyService voice;
    private final ShoppingListService shopping;
    private final ReminderService reminders;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public VoiceReplyHandlerImpl(VoiceReplyService voice, ShoppingListService shopping, ReminderService reminders,
            FeatureContextService contexts, WhenReader when) {
        this.voice = voice;
        this.shopping = shopping;
        this.reminders = reminders;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.VOICE_REPLY;
    }

    private void open(FeatureMessage message, String item) {
        contexts.open(message.accountId(), kind(), VoiceConstants.TALK_STEP, item);
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (ON.matcher(said).matches()) return Optional.of(on(message));
        if (OFF.matcher(said).matches()) return Optional.of(off(message));
        Matcher read = READ.matcher(said);
        if (!read.matches()) return Optional.empty();
        return VoiceItem.of(read.group(1)).map(i -> read(message, i, message.original(read, 1)));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        return refuse(message).or(() -> handle(message)).or(() -> settings(message)).or(() -> ask(message)).or(() -> listening(message, context));
    }

    private FeatureResult on(FeatureMessage message) {
        voice.change(message.userId(), s -> s.setEnabled(true));
        open(message, "");
        return FeatureResult.of(VoiceCodes.VOICE_ON).say(VoiceMessages.ON + (voice.ready() ? "" : VoiceMessages.NOT_READY));
    }

    private FeatureResult off(FeatureMessage message) {
        voice.change(message.userId(), s -> s.setEnabled(false));
        open(message, "");
        return FeatureResult.of(VoiceCodes.VOICE_OFF).say(VoiceMessages.OFF);
    }

    /** Nhờ đọc một thứ thì đọc đúng lần này, bật giọng nói nếu đang tắt. */
    private FeatureResult read(FeatureMessage message, VoiceItem item, String said) {
        if (!voice.setting(message.userId()).isEnabled()) voice.change(message.userId(), s -> s.setEnabled(true));
        open(message, said);
        var result = FeatureResult.of(VoiceCodes.VOICE_READ).with(ResultFields.ITEM, said);
        if (item.command() != null) return result.run(item.command());
        return shopping.current(message.userId(), null).map(l -> result.say(ShoppingView.message(l, null)))
                .orElseGet(() -> result.say(VoiceMessages.EMPTY_LIST));
    }

    // ------------------------------------------------------------------ nội dung riêng tư

    private Optional<FeatureResult> refuse(FeatureMessage message) {
        String said = message.folded();
        if (!said.startsWith(VoiceWords.DOC_) && !said.startsWith(VoiceWords.NOI_)) return Optional.empty();
        if (LOCKED.matcher(said).matches()) return Optional.of(FeatureResult.ask(VoiceMessages.LOCKED));
        if (SENSITIVE.matcher(said).matches()) return Optional.of(FeatureResult.ask(VoiceMessages.SENSITIVE));
        return OTHER_LANGUAGE.matcher(said).matches() ? Optional.of(FeatureResult.ask(VoiceMessages.ONLY_VIETNAMESE)) : Optional.empty();
    }

    // ------------------------------------------------------------------ chỉnh

    private Optional<FeatureResult> set(FeatureMessage message, Consumer<VoiceSetting> change, String field, Object value, String text) {
        voice.change(message.userId(), change);
        return Optional.of(FeatureResult.of(VoiceCodes.VOICE_SET).with(field, value).say(text));
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        return Decision.firstOf(new SettingPhrase(message), null,
                this::soundAndVoice, this::whenToSpeak, this::onOff);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class SettingPhrase {
        private final FeatureMessage message;
        private String said;

        private SettingPhrase(FeatureMessage message) {
            this.message = message;
        }
    }

    /** Tốc độ, âm lượng, giọng. */
    private Decision<Optional<FeatureResult>> soundAndVoice(SettingPhrase turn) {
        turn.said = turn.message.folded();
        if (FAST.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setSpeed(VoiceConstants.FAST), "speed", "fast",
                VoiceMessages.SPEED_FAST));
        if (SLOW.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setSpeed(VoiceConstants.SLOW), "speed", "slow",
                VoiceMessages.SPEED_SLOW));
        if (LOUD.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setVolume(VoiceConstants.LOUD), "speed", "loud",
                VoiceMessages.VOLUME_LOUD));
        if (QUIET.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setVolume(VoiceConstants.QUIET), "speed",
                "quiet", VoiceMessages.VOLUME_QUIET));
        Matcher other = VOICE.matcher(turn.said);
        if (other.matches()) {
            String wanted = switch (other.group(1)) {
                case VoiceWords.NU -> "female";
                case VoiceWords.NAM -> "male";
                case VoiceWords.MIEN_NAM -> "south";
                case VoiceWords.MIEN_TRUNG -> "central";
                default -> "north";
            };
            // “Nam” gõ không dấu có thể là nam giới hoặc miền Nam, chỉ có một giọng nên trả lời như nhau
            return Decision.of(Optional.of(FeatureResult.of(VoiceCodes.VOICE_SET).with(ResultFields.VOICE, wanted).say(VoiceMessages.ONE_VOICE)));
        }
        return Decision.next();
    }

    /** Khi nào thì đọc thành tiếng, đọc những gì. */
    private Decision<Optional<FeatureResult>> whenToSpeak(SettingPhrase turn) {
        if (REPLY_ONLY.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setMode(VoiceMode.REPLY_TO_VOICE), "mode",
                "reply_to_voice", VoiceMessages.MODE_REPLY));
        if (ALWAYS.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setMode(VoiceMode.ALWAYS), "mode", "always",
                VoiceMessages.MODE_ALWAYS));
        if (MORNING.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setMode(VoiceMode.MORNING), "schedule",
                "morning", VoiceMessages.MODE_MORNING));
        if (SHORT.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setShortOnly(true), "length", "short", VoiceMessages.SHORT));
        if (HIDE_AMOUNT.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setHideAmount(true), "hide_amount", true,
                VoiceMessages.HIDE_AMOUNT));
        if (WITH_TEXT.matcher(turn.said).matches()) return Decision.of(Optional.of(FeatureResult.of(VoiceCodes.VOICE_SET)
                .with(ResultFields.TEXT, true).say(VoiceMessages.WITH_TEXT)));
        if (NO_GROUP.matcher(turn.said).matches()) return Decision.of(Optional.of(FeatureResult.of(VoiceCodes.VOICE_SET)
                .with(ResultFields.GROUP, false).say(VoiceMessages.NOT_IN_GROUP)));
        return Decision.next();
    }

    /** Bật, tắt, nhỏ hơn, to hơn. */
    private Decision<Optional<FeatureResult>> onOff(SettingPhrase turn) {
        if (ON_SHORT.matcher(turn.said).matches()) return Decision.of(Optional.of(on(turn.message)));
        if (OFF_SHORT.matcher(turn.said).matches() || MUTED.matcher(turn.said).matches()) return Decision.of(Optional.of(off(turn.message)));
        if (SOFTER.matcher(turn.said).matches()) return Decision.of(set(turn.message, s -> s.setVolume(VoiceConstants.QUIET), "speed",
                "quiet", VoiceMessages.VOLUME_QUIET));
        return Decision.of(LOUDER.matcher(turn.said).matches()
                ? set(turn.message, s -> s.setVolume(VoiceConstants.LOUD), "speed", "loud", VoiceMessages.VOLUME_LOUD) : Optional.empty());
    }

    private Optional<FeatureResult> ask(FeatureMessage message) {
        String said = message.folded();
        var help = FeatureResult.of(VoiceCodes.VOICE_HELP);
        if (STATUS.matcher(said).matches()) return Optional.of(FeatureResult.of(VoiceCodes.VOICE_STATUS)
                .say(voice.setting(message.userId()).isEnabled() ? VoiceMessages.STATUS_ON + (voice.ready() ? "" : VoiceMessages.NOT_READY)
                : VoiceMessages.STATUS_OFF));
        if (QUALITY.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "quality").say(VoiceMessages.HELP_QUALITY));
        if (PRIVACY.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "privacy").say(VoiceMessages.HELP_PRIVACY));
        return SAVE.matcher(said).matches() ? Optional.of(help.with(ResultFields.TOPIC, "save").say(VoiceMessages.HELP_SAVE)) : Optional.empty();
    }

    // ------------------------------------------------------------------ khi đang nghe

    private Optional<FeatureResult> listening(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        String last = voice.last(message.accountId());
        var item = VoiceItem.of(ChatLanguage.fold(context.value()));
        Matcher more = MORE.matcher(said);
        if (more.matches()) return VoiceItem.of(more.group(1)).map(i -> read(message, i, message.original(more, 1)));
        if (REPEAT_ALL.matcher(said).matches() && item.isPresent()) return Optional.of(read(message, item.get(), context.value()));
        if (NOT_HEARD.matcher(said).matches()) {
            voice.change(message.userId(), s -> s.setSpeed(VoiceConstants.SLOW));
            return Optional.of(repeat(last).with(ResultFields.SPEED, "slow"));
        }
        if (REPEAT_LAST.matcher(said).matches()) {
            String[] lines = LINE_END.split(last.strip());
            return Optional.of(repeat(lines[lines.length - 1]).with(ResultFields.PART, "last"));
        }
        if (REPEAT.matcher(said).matches()) return Optional.of(repeat(last));
        if (CONTINUE.matcher(said).matches()) return Optional.of(FeatureResult.of(VoiceCodes.VOICE_CONTINUE).say(VoiceMessages.CONTINUED));
        if (SKIP.matcher(said).matches()) return Optional.of(FeatureResult.of(VoiceCodes.VOICE_SKIP).say(VoiceMessages.SKIPPED));
        if (AS_TEXT.matcher(said).matches()) return Optional.of(FeatureResult.of(VoiceCodes.VOICE_AS_TEXT)
                .say(last.isEmpty() ? VoiceMessages.AS_TEXT_ONLY : VoiceMessages.AS_TEXT.formatted(last)));
        if (FIRST_DONE.matcher(said).matches()) return Optional.of(firstDone(message));
        if (STOP.matcher(said).matches()) return Optional.of(FeatureResult.of(VoiceCodes.VOICE_STOP).say(VoiceMessages.STOPPED));
        Matcher daily = EVERY_DAY.matcher(said);
        return daily.matches() && item.isPresent() ? when.time(message.original(daily, 1), message.now()).flatMap(t -> {
            var rule = Recurrence.dailyAt(List.of(t));
            String text = VoiceMessages.SCHEDULE_TEXT.formatted(context.value(), context.value());
            var outcome = reminders.create(message.context(), new ParseResult(rule.nextAfter(message.now()), rule, null, text, false, null), text);
            return outcome instanceof ReminderService.CreateOutcome.Created
                    ? Optional.of(FeatureResult.of(VoiceCodes.VOICE_SCHEDULE).with(ResultFields.TIME, t)
                    .with(ResultFields.ITEM, context.value())
                    .say(VoiceMessages.SCHEDULED.formatted(VnFormat.time(t), context.value(), context.value()))) : Optional.empty();
        }) : Optional.empty();
    }

    /** Vừa nghe lịch xong: “việc đầu tiên xong rồi” là việc đầu trong lịch hôm nay. */
    private FeatureResult firstDone(FeatureMessage message) {
        var result = FeatureResult.of(VoiceCodes.REMINDER_DONE).with(ResultFields.INDEX, 1);
        var today = reminders.today(message.context().user());
        if (today.isEmpty()) return result.say(VoiceMessages.NO_WORK);
        reminders.act(message.context().user(), today.getFirst().getId(), ReminderService.Action.DONE);
        return result.say(VoiceMessages.WORK_DONE.formatted(today.getFirst().getContent()));
    }

    private static FeatureResult repeat(String text) {
        return FeatureResult.of(VoiceCodes.VOICE_REPEAT).say(text.isBlank() ? VoiceMessages.NOTHING_READ : VoiceMessages.REPEATED.formatted(text));
    }
}
