package vn.botnhacviec.feedback.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.feedback.constants.FeedbackLimits;
import vn.botnhacviec.feedback.constants.NoteKind;
import vn.botnhacviec.feedback.constants.OwnerNoteMessages;
import vn.botnhacviec.feedback.dto.OwnerNote;
import vn.botnhacviec.feedback.repository.OwnerNoteRepository;
import vn.botnhacviec.feedback.service.OwnerNoteService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.PhraseMasker;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class OwnerNoteServiceImpl implements OwnerNoteService {

    private final OwnerNoteRepository notes;
    private final UserNotificationService notifications;
    private final AccountGuardService guard;
    private final TimeProvider time;

    public OwnerNoteServiceImpl(OwnerNoteRepository notes, UserNotificationService notifications, AccountGuardService guard, TimeProvider time) {
        this.notes = notes;
        this.notifications = notifications;
        this.guard = guard;
        this.time = time;
    }

    @Override
    public String send(long userId, NoteKind kind, String text) {
        String said = text.strip();
        if (ChatLanguage.password(said)) return OwnerNoteMessages.PASSWORD;
        if (said.length() < FeedbackLimits.MIN_NOTE) return OwnerNoteMessages.TOO_SHORT;
        if (said.length() > FeedbackLimits.MAX_NOTE) return OwnerNoteMessages.TOO_LONG.formatted(FeedbackLimits.MAX_NOTE);
        Instant now = time.now();
        if (notes.countSince(userId, now.minus(Duration.ofDays(1)).getEpochSecond()) >= FeedbackLimits.NOTES_PER_DAY)
            return OwnerNoteMessages.ENOUGH.formatted(FeedbackLimits.NOTES_PER_DAY);
        String masked = PhraseMasker.mask(said);
        notes.insert(userId, kind, masked, now.getEpochSecond());
        notes.deleteBefore(now.getEpochSecond() - FeedbackLimits.KEEP_NOTE_SECONDS);
        guard.admins().stream().filter(owner -> owner != userId).forEach(owner ->
                notifications.send(owner, OutgoingMessage.of(OwnerNoteMessages.TO_OWNER.formatted(kind.icon(), userId, kind.shown(), masked))));
        String reply = (guard.admin(userId) ? OwnerNoteMessages.SENT_BY_OWNER : OwnerNoteMessages.SENT).formatted(kind.shown(), masked);
        return masked.equals(said) ? reply : reply + OwnerNoteMessages.MASKED;
    }

    @Override
    public boolean canRead(long userId) {
        return guard.admin(userId);
    }

    @Override
    public List<OwnerNote> latest() {
        return notes.findLatest(FeedbackLimits.NOTES_SHOWN);
    }
}
