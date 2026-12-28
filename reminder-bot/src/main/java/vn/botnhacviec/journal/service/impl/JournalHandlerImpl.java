package vn.botnhacviec.journal.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.IntentBoundary;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.AbsorbGuardService;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.journal.constants.JournalCodes;
import vn.botnhacviec.journal.constants.JournalConstants;
import vn.botnhacviec.journal.constants.JournalMessages;
import vn.botnhacviec.journal.constants.MoodWords;
import vn.botnhacviec.journal.domain.JournalEntry;
import vn.botnhacviec.journal.service.JournalReader;
import vn.botnhacviec.journal.service.JournalService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.journal.constants.JournalPatterns.*;

/** “Nhật ký: hôm nay…”, “bật nhật ký 21h30” và câu trả lời buổi tối. */
@Service
public class JournalHandlerImpl implements FeatureHandler {

    private static final LocalTime USUAL_TIME = LocalTime.of(21, 30);

    private final JournalService journal;
    private final JournalReader reader;
    private final FeatureContextService contexts;
    private final WhenReader when;
    private final AbsorbGuardService guard;

    public JournalHandlerImpl(JournalService journal, JournalReader reader, FeatureContextService contexts, WhenReader when, AbsorbGuardService guard) {
        this.guard = guard;
        this.journal = journal;
        this.reader = reader;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.JOURNAL;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        var direct = settings(message, false).or(() -> reader.answer(message, null)).or(() -> write(message));
        return direct.isPresent() ? direct : lateAnswer(message);
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(JournalConstants.DELETE_STEP) || context.at(JournalConstants.CLEAR_STEP)) {
            var answer = confirm(message, context);
            if (answer.isPresent()) return answer;
        }
        var known = settings(message, true).or(() -> reader.answer(message, context)).or(() -> write(message));
        if (known.isPresent()) return known;
        if (context.at(JournalConstants.ASKED_STEP)) return answer(message, LocalDate.parse(context.value()));
        return context.at(JournalConstants.WROTE_STEP) ? edit(message, LocalDate.parse(context.value()))
                : pageCommands(message, LocalDate.parse(context.value().isEmpty() ? message.today().toString() : context.value()));
    }

    private void open(FeatureMessage message, String step, LocalDate day) {
        contexts.open(message.accountId(), kind(), step, day.toString());
    }

    // ------------------------------------------------------------------ bật, tắt

    private Optional<FeatureResult> settings(FeatureMessage message, boolean talking) {
        String said = message.folded();
        Matcher on = ON.matcher(said);
        if (on.matches()) {
            LocalTime at = on.group(1) == null ? USUAL_TIME : when.time(message.original(on, 1), message.now()).orElse(USUAL_TIME);
            return Optional.of(askAt(message, at).as(JournalCodes.JOURNAL_ON));
        }
        if (OFF.matcher(said).matches()) {
            journal.changeSetting(message.userId(), s -> s.setAskAt(null));
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_OFF).say(JournalMessages.OFF));
        }
        if (CLEAR.matcher(said).matches()) {
            open(message, JournalConstants.CLEAR_STEP, message.today());
            return Optional.of(FeatureResult.ask(JournalMessages.ASK_CLEAR.formatted(journal.all(message.userId()).size())));
        }
        if (!talking) return Optional.empty();
        Matcher at = ASK_AT.matcher(said);
        if (at.matches()) return when.time(message.original(at, 1), message.now()).map(t -> askAt(message, t));
        if (LATER.matcher(said).matches()) return Optional.of(FeatureResult.ask(JournalMessages.ASK_TIME));
        if (!WEEKEND.matcher(said).matches()) return Optional.empty();
        var s = journal.changeSetting(message.userId(), x -> {
            x.setWeekendOnly(true);
            if (x.getAskAt() == null) x.setAskAt(USUAL_TIME);
        });
        return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_SET).with(ResultFields.DAYS, "weekend")
                .say(JournalMessages.WEEKEND.formatted(VnFormat.time(s.getAskAt()))));
    }

    private FeatureResult askAt(FeatureMessage message, LocalTime at) {
        journal.changeSetting(message.userId(), s -> {
            s.setAskAt(at);
            s.setSkipped(0);
        });
        open(message, JournalConstants.SHOWN_STEP, message.today());
        return FeatureResult.of(JournalCodes.JOURNAL_SET).with(ResultFields.TIME, at).say(JournalMessages.ON.formatted(VnFormat.time(at)));
    }

    // ------------------------------------------------------------------ viết

    private Optional<FeatureResult> write(FeatureMessage message) {
        String said = message.folded();
        Matcher yesterday = APPEND_YESTERDAY.matcher(said);
        if (yesterday.matches()) return Optional.of(add(message, message.today().minusDays(1), message.original(yesterday, 1))
                .with(ResultFields.DATE, message.today().minusDays(1)));
        Matcher write = WRITE.matcher(said);
        if (!write.matches() || NOT_WRITING.matcher(said).matches() || message.question()) return Optional.empty();
        return Optional.of(add(message, OF_YESTERDAY.matcher(said).matches() ? message.today().minusDays(1) : message.today(), message.original(write, 1)));
    }

    private FeatureResult add(FeatureMessage message, LocalDate day, String text) {
        var entry = journal.write(message.userId(), day, text);
        journal.changeSetting(message.userId(), s -> s.setSkipped(0));
        open(message, JournalConstants.WROTE_STEP, day);
        return FeatureResult.of(JournalCodes.JOURNAL_ADD).with(ResultFields.TEXT, text)
                .say(JournalMessages.ADDED.formatted(JournalReaderImpl.name(day), entry.getMood() == null ? ""
                : JournalMessages.MOOD.formatted(entry.getMood())));
    }

    /** Câu hỏi gửi từ tối, ngữ cảnh ngắn đã hết nhưng vẫn trong ba giờ. Chỉ nhận câu kể, không nhận lệnh. */
    private Optional<FeatureResult> lateAnswer(FeatureMessage message) {
        var setting = journal.setting(message.userId());
        long now = message.now().atZone(message.context().user().zone()).toEpochSecond();
        if (setting.getAskedAt() == null || now - setting.getAskedAt() > JournalConstants.ANSWER_HOURS * TimeUnits.SECONDS_PER_HOUR
                || setting.getSkipped() == 0) return Optional.empty();
        return answer(message, setting.getAskedOn());
    }

    private Optional<FeatureResult> answer(FeatureMessage message, LocalDate day) {
        String said = message.folded();
        if (SKIP.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_SKIP).say(JournalMessages.SKIPPED));
        }
        if (OTHER_PROMPT.matcher(said).matches()) {
            open(message, JournalConstants.ASKED_STEP, day);
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_NEW_PROMPT).say(JournalMessages.ASK.formatted(journal.nextPrompt(message.userId()))));
        }
        var mood = mood(said);
        if (mood.isPresent()) {
            journal.mood(message.userId(), day, mood.get());
            journal.changeSetting(message.userId(), s -> s.setSkipped(0));
            open(message, JournalConstants.WROTE_STEP, day);
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_ADD)
                    .with(ResultFields.MOOD, SCORE.matcher(said).matches() ? mood.get() : null)
                    .say(JournalMessages.MOOD_ONLY.formatted(JournalReaderImpl.name(day), mood.get())));
        }
        boolean business = message.question() || OTHER_BUSINESS.matcher(said).matches()
                || MoneyWordsReader.first(message.text()).isPresent() || guard.isOrder(kind(), message.text());
        String entryText=IntentBoundary.FILLER.matcher(message.raw().strip()).replaceFirst("");
        return business || entryText.isBlank() ? Optional.empty() : Optional.of(add(message, day, entryText));
    }

    private static Optional<Integer> mood(String said) {
        Matcher score = SCORE.matcher(said);
        if (score.matches()) return Optional.of(Math.clamp(Integer.parseInt(score.group(1)), 1, 10));
        return MoodWords.SCORES.entrySet().stream().filter(e -> e.getKey().matcher(said).matches()).map(Map.Entry::getValue).findFirst();
    }

    // ------------------------------------------------------------------ chỉnh trang vừa viết

    private Optional<FeatureResult> edit(FeatureMessage message, LocalDate day) {
        String said = message.folded();
        var page = journal.on(message.userId(), day);
        if (page.isEmpty()) return Optional.empty();
        Matcher append = APPEND.matcher(said);
        var command = pageCommands(message, day);
        if (command.isPresent()) return command;
        if (append.matches()) return Optional.of(append(message, day, message.original(append, 1)));
        Matcher edit = EDIT.matcher(said);
        if (edit.matches()) {
            String text = message.original(edit, 1);
            journal.change(page.get(), e -> e.setContent(withoutLast(e, text)));
            open(message, JournalConstants.WROTE_STEP, day);
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_EDIT).with(ResultFields.TEXT, text)
                    .say(JournalMessages.EDITED.formatted(JournalReaderImpl.name(day))));
        }
        return Optional.empty();
    }

    @Override
    public Optional<FeatureResult> absorb(FeatureMessage message, FeatureContext context) {
        if (!context.at(JournalConstants.WROTE_STEP)) return Optional.empty();
        String said = message.folded();
        boolean business = message.question() || OTHER_BUSINESS.matcher(said).matches()
                || MoneyWordsReader.first(message.text()).isPresent() || said.split(" ").length < 3;
        return business ? Optional.empty() : Optional.of(append(message, LocalDate.parse(context.value()), message.raw().strip()));
    }

    /** Thay đoạn viết sau cùng bằng text; text rỗng là bỏ hẳn đoạn đó. */
    private static String withoutLast(JournalEntry entry, String text) {
        int at = entry.getContent().lastIndexOf('\n');
        String before = at < 0 ? "" : entry.getContent().substring(0, at);
        return before.isEmpty() ? text : text.isEmpty() ? before : before + "\n" + text;
    }

    private FeatureResult append(FeatureMessage message, LocalDate day, String text) {
        journal.write(message.userId(), day, text);
        open(message, JournalConstants.WROTE_STEP, day);
        return FeatureResult.of(JournalCodes.JOURNAL_APPEND).with(ResultFields.TEXT, text).say(JournalMessages.APPENDED.formatted(JournalReaderImpl.name(day)));
    }

    private Optional<FeatureResult> pageCommands(FeatureMessage message, LocalDate day) {
        String said = message.folded();
        var page = journal.on(message.userId(), day);
        if (page.isEmpty()) return Optional.empty();
        if (UNDO.matcher(said).matches()) {
            journal.change(page.get(), e -> e.setContent(withoutLast(e, "")));
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_UNDO).say(JournalMessages.UNDONE));
        }
        if (YESTERDAY_PAGE.matcher(said).matches()) {
            LocalDate yesterday = message.today().minusDays(1);
            journal.move(message.userId(), page.get(), yesterday);
            open(message, JournalConstants.WROTE_STEP, yesterday);
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_SET).with(ResultFields.DATE, yesterday)
                    .say(JournalMessages.MOVED.formatted(JournalReaderImpl.name(yesterday))));
        }
        if (DELETE.matcher(said).matches()) {
            open(message, JournalConstants.DELETE_STEP, day);
            return Optional.of(FeatureResult.ask(JournalMessages.ASK_DELETE.formatted(JournalReaderImpl.name(day))));
        }
        if (LOCK.matcher(said).matches()) return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_LOCK).say(JournalMessages.LOCK));
        if (PHOTO.matcher(said).matches()) return Optional.of(FeatureResult.ask(JournalMessages.PHOTO));
        return TO_NOTE.matcher(said).matches() ? Optional.of(FeatureResult.command(JournalMessages.NOTE_COMMAND.formatted(page.get()
                .getContent()))) : Optional.empty();
    }

    private Optional<FeatureResult> confirm(FeatureMessage message, FeatureContext context) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        LocalDate day = LocalDate.parse(context.value());
        open(message, JournalConstants.SHOWN_STEP, day);
        if (!yes) return Optional.of(FeatureResult.of(JournalCodes.NONE).say(JournalMessages.KEPT));
        if (context.at(JournalConstants.CLEAR_STEP)) {
            journal.clear(message.userId());
            return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_CLEAR).say(JournalMessages.CLEARED));
        }
        journal.on(message.userId(), day).ifPresent(journal::remove);
        return Optional.of(FeatureResult.of(JournalCodes.JOURNAL_DELETE).say(JournalMessages.DELETED.formatted(JournalReaderImpl.name(day))));
    }
}
