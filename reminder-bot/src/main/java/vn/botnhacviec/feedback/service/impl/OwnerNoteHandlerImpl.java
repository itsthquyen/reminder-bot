package vn.botnhacviec.feedback.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feedback.constants.FeedbackLimits;
import vn.botnhacviec.feedback.constants.NoteKind;
import vn.botnhacviec.feedback.constants.OwnerNoteCodes;
import vn.botnhacviec.feedback.constants.OwnerNoteMessages;
import vn.botnhacviec.feedback.constants.OwnerNotePatterns;
import vn.botnhacviec.feedback.service.OwnerNoteService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/** “Góp ý: …”, “báo lỗi: …”. Sau chữ đó là lời của người dùng, nhắc tới việc gì cũng không phải nhờ làm việc đó. */
@Service
public class OwnerNoteHandlerImpl implements FeatureHandler {

    private final OwnerNoteService notes;
    private final FeatureContextService contexts;

    public OwnerNoteHandlerImpl(OwnerNoteService notes, FeatureContextService contexts) {
        this.notes = notes;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.FEEDBACK;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        for (var pattern : List.of(OwnerNotePatterns.WITH_MARK, OwnerNotePatterns.TO_BOT)) {
            Matcher match = pattern.matcher(said);
            if (match.matches()) return Optional.of(send(message, kindOf(match.group(1)), message.original(match, 2)));
        }
        Matcher told = OwnerNotePatterns.TELL.matcher(said);
        if (told.matches()) return Optional.of(send(message, NoteKind.IDEA, message.original(told, 1)));
        Matcher empty = OwnerNotePatterns.EMPTY.matcher(said);
        if (empty.matches()) return Optional.of(ask(message, kindOf(empty.group(1))));
        return OwnerNotePatterns.LIST.matcher(said).matches() && notes.canRead(message.userId()) ? Optional.of(list(message)) : Optional.empty();
    }

    /** Tin ngay sau câu hỏi “bạn muốn góp ý điều gì”. */
    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (!context.at(FeedbackLimits.WAITING) || !OwnerNotePatterns.NEVER_MIND.matcher(message.folded()).matches()) return Optional.empty();
        contexts.close(message.accountId());
        return Optional.of(FeatureResult.ask(OwnerNoteMessages.NEVER_MIND));
    }

    @Override
    public Optional<FeatureResult> absorb(FeatureMessage message, FeatureContext context) {
        return context.at(FeedbackLimits.WAITING) ? Optional.of(send(message, NoteKind.valueOf(context.value()), message.raw())) : Optional.empty();
    }

    private static NoteKind kindOf(String word) {
        return OwnerNotePatterns.BUG.matcher(word).matches() ? NoteKind.BUG : NoteKind.IDEA;
    }

    private FeatureResult ask(FeatureMessage message, NoteKind kind) {
        contexts.open(message.accountId(), kind(), FeedbackLimits.WAITING, kind.name());
        return FeatureResult.ask(OwnerNoteMessages.ASK.formatted(kind.shown()));
    }

    private FeatureResult send(FeatureMessage message, NoteKind kind, String text) {
        contexts.close(message.accountId());
        return FeatureResult.of(OwnerNoteCodes.SEND).with(ResultFields.KIND, kind).say(notes.send(message.userId(), kind, text));
    }

    private FeatureResult list(FeatureMessage message) {
        var latest = notes.latest();
        var zone = message.context().user().zone();
        return FeatureResult.of(OwnerNoteCodes.LIST).with(ResultFields.COUNT, latest.size()).say(latest.isEmpty() ? OwnerNoteMessages.LIST_NONE
                : OwnerNoteMessages.LIST + latest.stream().map(n -> OwnerNoteMessages.LINE.formatted(n.kind().icon(),
                VnFormat.dayMonth(Instant.ofEpochSecond(n.createdAt()).atZone(zone).toLocalDate()), n.userId(), n.text())).collect(Collectors.joining()));
    }
}
