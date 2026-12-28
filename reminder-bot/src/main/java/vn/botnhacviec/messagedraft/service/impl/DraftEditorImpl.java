package vn.botnhacviec.messagedraft.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.IntentBoundary;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.messagedraft.constants.DraftCodes;
import vn.botnhacviec.messagedraft.constants.DraftConstants;
import vn.botnhacviec.messagedraft.constants.DraftKind;
import vn.botnhacviec.messagedraft.constants.DraftMessages;
import vn.botnhacviec.messagedraft.constants.DraftTone;
import vn.botnhacviec.messagedraft.constants.DraftWords;
import vn.botnhacviec.messagedraft.domain.MessageDraft;
import vn.botnhacviec.messagedraft.dto.Draft;
import vn.botnhacviec.messagedraft.repository.MessageDraftRepository;
import vn.botnhacviec.messagedraft.service.DraftEditor;
import vn.botnhacviec.messagedraft.service.DraftWriter;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.transferqr.dto.QrRequest;
import vn.botnhacviec.transferqr.service.QrPresenter;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static vn.botnhacviec.messagedraft.constants.DraftPatterns.*;

@Service
public class DraftEditorImpl implements DraftEditor {

    private final DraftWriter writer;
    private final MessageDraftRepository saved;
    private final ReminderService reminders;
    private final QrPresenter codes;
    private final FeatureContextService contexts;
    private final WhenReader when;
    private final TimeProvider time;

    public DraftEditorImpl(DraftWriter writer, MessageDraftRepository saved, ReminderService reminders, QrPresenter codes,
            FeatureContextService contexts, WhenReader when, TimeProvider time) {
        this.writer = writer;
        this.saved = saved;
        this.reminders = reminders;
        this.codes = codes;
        this.contexts = contexts;
        this.when = when;
        this.time = time;
    }

    @Override
    public Optional<FeatureResult> edit(FeatureMessage message, Draft draft) {
        return refuse(message, draft).or(() -> finish(message, draft)).or(() -> choose(message, draft)).or(() -> details(message, draft))
                .or(() -> wording(message, draft)).or(() -> tone(message, draft));
    }

    private FeatureResult show(FeatureMessage message, Draft draft, FeatureResult result) {
        contexts.open(message.accountId(), FeatureKind.MESSAGE_DRAFT, DraftConstants.TALK_STEP, draft.pack());
        return result.say(DraftMessages.DRAFT.formatted(writer.write(draft)) + (draft.tone() == DraftTone.ENGLISH ? DraftMessages.ENGLISH_NOTE : ""));
    }

    // ------------------------------------------------------------------ việc bot không làm

    private Optional<FeatureResult> refuse(FeatureMessage message, Draft draft) {
        String said = message.folded();
        if (IMPERSONATE.matcher(said).matches()) return Optional.of(FeatureResult.ask(DraftMessages.NO_IMPERSONATION));
        if (THREAT.matcher(said).matches()) return Optional.of(FeatureResult.ask(DraftMessages.NO_THREAT));
        if (SEND.matcher(said).matches()) return Optional.of(FeatureResult.ask(DraftMessages.USER_SENDS));
        return WANTS_MORE.matcher(said).matches() ? Optional.of(FeatureResult.ask(DraftMessages.MORE_DEBT.formatted(draft.get(Draft.TO)))) : Optional.empty();
    }

    // ------------------------------------------------------------------ xong, giữ, bỏ

    private Optional<FeatureResult> finish(FeatureMessage message, Draft draft) {
        String said = message.folded();
        if (CANCEL.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(DraftCodes.DRAFT_CANCEL).say(DraftMessages.CANCELLED));
        }
        if (SAVE.matcher(said).matches()) return Optional.of(save(message, draft, true));
        if (DONE.matcher(said).matches()) return Optional.of(FeatureResult.of(DraftCodes.DRAFT_DONE).say(DraftMessages.DONE));
        if (KEEP.matcher(said).matches()) return Optional.of(save(message, draft, false));
        if (QR.matcher(said).matches()) {
            var amount = MoneyWordsReader.first(draft.get(Draft.AMOUNT));
            return Optional.of(codes.show(message, QrRequest.of(amount.orElse(0), "").from(draft.get(Draft.TO), false), DraftCodes.QR_CREATE));
        }
        Matcher remind = REMIND.matcher(said);
        return remind.matches() ? remind(message, draft, message.original(remind, 1)) : Optional.empty();
    }

    private FeatureResult save(FeatureMessage message, Draft draft, boolean template) {
        saved.save(new MessageDraft(message.userId(), writer.write(draft), template, time.now().getEpochSecond()));
        return FeatureResult.of(template ? DraftCodes.DRAFT_TEMPLATE_SAVE : DraftCodes.DRAFT_KEEP)
                .say(template ? DraftMessages.TEMPLATE_SAVED : DraftMessages.KEPT);
    }

    private Optional<FeatureResult> remind(FeatureMessage message, Draft draft, String at) {
        return when.time(at, message.now()).flatMap(t -> {
            LocalDateTime fire = when.date(at, message.now()).orElse(message.today()).atTime(t);
            if (!fire.isAfter(message.now())) fire = fire.plusDays(1);
            String text = DraftMessages.REMIND.formatted(draft.get(Draft.TO));
            var outcome = reminders.create(message.context(), new ParseResult(fire, null, null, text, false, null), text);
            if (!(outcome instanceof ReminderService.CreateOutcome.Created)) return Optional.empty();
            save(message, draft, false);
            return Optional.of(FeatureResult.of(DraftCodes.REMINDER_ADD).with(ResultFields.TIME, t)
                    .say(DraftMessages.REMINDED.formatted(VnFormat.when(fire, message.today()))));
        });
    }

    // ------------------------------------------------------------------ chọn mẫu

    private Optional<FeatureResult> choose(FeatureMessage message, Draft draft) {
        String said = message.folded();
        Matcher several = SEVERAL.matcher(said);
        if (several.matches()) {
            int count = Math.min(Math.clamp(Integer.parseInt(several.group(1)), 1, DraftConstants.MAX_VARIANTS), writer.variants(draft));
            contexts.open(message.accountId(), FeatureKind.MESSAGE_DRAFT, DraftConstants.TALK_STEP, draft.index(0).pack());
            String all = IntStream.range(0, count).mapToObj(i -> DraftMessages.VARIANT.formatted(i + 1, writer.write(draft.index(i))))
                    .collect(Collectors.joining());
            return Optional.of(FeatureResult.of(DraftCodes.DRAFT_VARIANTS).with(ResultFields.COUNT, several.group(1))
                    .say(DraftMessages.VARIANTS.formatted(count, all)));
        }
        if (ANOTHER.matcher(said).matches()) return Optional.of(show(message, draft.index(draft.index() + 1),
                FeatureResult.of(DraftCodes.DRAFT_VARIANTS).with(ResultFields.COUNT, 1)));
        if (OPENING.matcher(said).matches()) return Optional.of(show(message, draft.index(draft.index() + 1),
                FeatureResult.of(DraftCodes.DRAFT_REWRITE).with(ResultFields.PART, "opening")));
        Matcher pick = PICK.matcher(said);
        if (!pick.matches()) return Optional.empty();
        int index = switch (pick.group(1)) {
            case DraftWords.DAU, DraftWords.DAU_TIEN, DraftWords.NHAT -> 1;
            case DraftWords.HAI -> 2;
            case DraftWords.BA -> 3;
            case DraftWords.CUOI -> writer.variants(draft);
            default -> Math.max(1, Integer.parseInt(pick.group(1)));
        };
        return Optional.of(show(message, draft.index(index - 1), FeatureResult.of(DraftCodes.DRAFT_PICK).with(ResultFields.INDEX, index)));
    }

    // ------------------------------------------------------------------ đổi chi tiết

    private Optional<FeatureResult> details(FeatureMessage message, Draft draft) {
        String said = message.folded();
        var set = FeatureResult.of(DraftCodes.DRAFT_SET);
        Matcher reason = REASON.matcher(said);
        if (reason.matches()) return Optional.of(show(message, draft.with(Draft.REASON, message.original(reason, 1)),
                set.with(ResultFields.REASON, message.original(reason, 1))));
        Matcher until = UNTIL.matcher(said);
        if (until.matches()) return when.date(message.original(until, 1), message.now()).map(d -> {
            String from = draft.get(Draft.WHEN).isEmpty() ? MessageDraftHandlerImpl.day(message.today()) : draft.get(Draft.WHEN);
            return show(message, new Draft(DraftKind.LEAVE, draft.tone(), 0, draft.details(), draft.extras())
                    .with(Draft.WHEN, DraftMessages.UNTIL.formatted(from, MessageDraftHandlerImpl.day(d))),
                    set.with(ResultFields.UNTIL, d));
        });
        Matcher due = DUE.matcher(said);
        if (due.matches()) return when.date(message.original(due, 1), message.now())
                .map(d -> show(message, draft.with(Draft.DUE, MessageDraftHandlerImpl.day(d)), set.with(ResultFields.DUE, d)));
        Matcher pronoun = PRONOUN.matcher(said);
        if (pronoun.matches()) return Optional.of(show(message, draft.with(Draft.ME, message.original(pronoun, 1)),
                set.with(ResultFields.PRONOUN, message.original(pronoun, 1))));
        Matcher name = NAME.matcher(said);
        if (name.matches()) return Optional.of(show(message, draft.with(Draft.NAME, message.original(name, 1)),
                set.with(ResultFields.NAME, message.original(name, 1))));
        Matcher both = BOTH.matcher(said);
        if (both.matches()) return Optional.of(show(message, draft.with(Draft.TO, message.original(both, 1)).with(Draft.NAME, null),
                FeatureResult.of(DraftCodes.DRAFT_NEW).with(ResultFields.RECIPIENT, message.original(both, 1))));
        Matcher to = IntentBoundary.LANDLORD.matcher(ChatLanguage.fold(message.raw()));
        if(to.matches()) {
            String recipient=message.raw().substring(to.start(1)).strip();
            return Optional.of(show(message,draft.with(Draft.TO,recipient).with(Draft.ME,null),set.with(ResultFields.RECIPIENT,recipient)));
        }
        to=RECIPIENT.matcher(said);
        return to.matches() ? Optional.of(show(message, draft.with(Draft.TO, message.original(to, 1)).with(Draft.ME, null),
                set.with(ResultFields.RECIPIENT, message.original(to, 1)))) : Optional.empty();
    }

    // ------------------------------------------------------------------ đổi cách viết

    private Optional<FeatureResult> wording(FeatureMessage message, Draft draft) {
        String said = message.folded();
        var set = FeatureResult.of(DraftCodes.DRAFT_SET);
        if (EMOJI.matcher(said).matches()) return Optional.of(show(message, draft.with(Draft.EMOJI, "true"), set.with(ResultFields.EMOJI, true)));
        if (ENGLISH.matcher(said).matches()) return Optional.of(show(message, draft.tone(DraftTone.ENGLISH), set.with(ResultFields.LANGUAGE, "en")));
        if (DROP_LAST.matcher(said).matches()) return Optional.of(show(message, draft.with(Draft.DROP_LAST, "true"),
                FeatureResult.of(DraftCodes.DRAFT_REMOVE).with(ResultFields.PART, "last")));
        Matcher words = MAX_WORDS.matcher(said);
        if (words.matches()) return Optional.of(show(message, draft.tone(DraftTone.SHORT).with(Draft.MAX_WORDS, words.group(1)),
                set.with(ResultFields.MAX_WORDS, words.group(1))));
        Matcher add = ADD.matcher(said);
        if (!add.matches() || draft.extras().size() >= DraftConstants.MAX_EXTRAS) return Optional.empty();
        String text = message.text().substring(add.start(1), add.end(1));
        boolean will = said.substring(0, add.start(1)).endsWith(DraftWords.SE_);
        String whole = will ? message.text().substring(add.start(1) - 3, add.end(1)) : text;
        return Optional.of(show(message, draft.plus(whole), FeatureResult.of(DraftCodes.DRAFT_ADD).with(ResultFields.TEXT, whole)));
    }

    /** Chỉ nhận câu ngắn có đúng chữ chỉ giọng, để không nuốt câu nói chuyện khác. */
    private Optional<FeatureResult> tone(FeatureMessage message, Draft draft) {
        String said = message.folded();
        if (message.question()) return Optional.empty();
        if (OLD.matcher(said).matches()) return Optional.of(show(message, draft.tone(DraftTone.RESPECT),
                FeatureResult.of(DraftCodes.DRAFT_SET).with(ResultFields.TONE, DraftWords.TONE_RESPECT)));
        if (DONT_OFFEND.matcher(said).matches()) {
            boolean corny = said.contains(DraftWords.SEN);
            return Optional.of(show(message, draft.tone(corny ? DraftTone.SHORT : DraftTone.GENTLE), FeatureResult.of(DraftCodes.DRAFT_SET)
                    .with(ResultFields.TONE, corny ? DraftWords.TONE_NOT_CORNY : DraftWords.TONE_KEEP_PEACE)));
        }
        if (said.split(" ").length > DraftConstants.MAX_TONE_WORDS) return Optional.empty();
        Matcher tone = TONE.matcher(said);
        var wanted = MoneyWordsReader.first(message.text()).isPresent() ? Optional.<DraftTone>empty() : DraftTone.in(said);
        if (!tone.matches() || wanted.isEmpty()) return Optional.empty();
        if (wanted.get() == DraftTone.POEM) return Optional.of(draft.kind() == DraftKind.WISH
                ? show(message, draft.tone(DraftTone.POEM), FeatureResult.of(DraftCodes.DRAFT_SET).with(ResultFields.STYLE, "poem"))
                : FeatureResult.of(DraftCodes.DRAFT_SET).with(ResultFields.STYLE, "poem").say(DraftMessages.POEM_ONLY_WISH));
        return Optional.of(show(message, draft.tone(wanted.get()), FeatureResult.of(DraftCodes.DRAFT_SET).with(ResultFields.TONE, message.original(tone, 1))));
    }
}
