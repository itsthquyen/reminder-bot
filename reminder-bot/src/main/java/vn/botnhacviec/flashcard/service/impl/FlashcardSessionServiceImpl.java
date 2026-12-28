package vn.botnhacviec.flashcard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.flashcard.constants.FlashcardCodes;
import vn.botnhacviec.flashcard.constants.FlashcardConstants;
import vn.botnhacviec.flashcard.constants.FlashcardMessages;
import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardDeck;
import vn.botnhacviec.flashcard.dto.ReviewSession;
import vn.botnhacviec.flashcard.service.FlashcardReviewService;
import vn.botnhacviec.flashcard.service.FlashcardService;
import vn.botnhacviec.flashcard.service.FlashcardSessionService;
import vn.botnhacviec.flashcard.utils.FlashcardView;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.flashcard.constants.FlashcardPatterns.*;

@Service
public class FlashcardSessionServiceImpl implements FlashcardSessionService {

    private final FlashcardService flashcards;
    private final FlashcardReviewService reviews;
    private final FeatureContextService contexts;

    public FlashcardSessionServiceImpl(FlashcardService flashcards, FlashcardReviewService reviews, FeatureContextService contexts) {
        this.flashcards = flashcards;
        this.reviews = reviews;
        this.contexts = contexts;
    }

    // ------------------------------------------------------------------ bắt đầu

    @Override
    public Optional<FeatureResult> start(FeatureMessage message, boolean talking) {
        String said = message.folded();
        var all = ReviewSession.everything();
        var result = FeatureResult.of(FlashcardCodes.REVIEW_START);
        if (START.matcher(said).matches()) return Optional.of(begin(message, result, all, ""));
        Matcher deck = START_DECK.matcher(said);
        if (deck.matches()) {
            String name = message.original(deck, 1);
            var found = flashcards.deck(message.userId(), name);
            if (found.isEmpty()) return Optional.of(empty(message, result.with(ResultFields.DECK, name),
                    FlashcardMessages.DECK_NONE.formatted(name) + " " + FlashcardMessages.HOW_TO_ADD));
            flashcards.useDeck(message.userId(), name);
            return Optional.of(begin(message, result.with(ResultFields.DECK, name),
                    new ReviewSession(0, ReviewSession.UNLIMITED, false, List.of(found.get().getId())), ""));
        }
        if (START_WEAK.matcher(said).matches()) return Optional.of(begin(message, result.with(ResultFields.FILTER, "weak"), all.onlyWeak(), ""));
        if (!talking) return Optional.empty();
        if (START_NOW.matcher(said).matches()) return Optional.of(begin(message, result, all, ""));
        Matcher some = START_SOME.matcher(said);
        if (some.matches()) return Optional.of(begin(message, result.with(ResultFields.LIMIT, some.group(1)),
                all.limit(Math.max(1, Integer.parseInt(some.group(1)))), ""));
        Matcher mix = MIX.matcher(said);
        if (!mix.matches()) return Optional.empty();
        String name = message.original(mix, 1);
        var found = flashcards.deck(message.userId(), name);
        if (found.isEmpty()) return Optional.of(empty(message, result.with(ResultFields.DECK_ADD, name), FlashcardMessages.DECK_NONE.formatted(name)));
        var session = contexts.current(message.accountId())
                .filter(c -> c.kind() == FeatureKind.FLASHCARD && c.at(FlashcardConstants.ASKED_STEP))
                .map(c -> ReviewSession.unpack(c.value())).orElse(all);
        return Optional.of(begin(message, result.with(ResultFields.DECK_ADD, name), session.plus(found.get().getId()),
                FlashcardMessages.MIXED.formatted(found.get().getName())));
    }

    private FeatureResult empty(FeatureMessage message, FeatureResult result, String text) {
        contexts.open(message.accountId(), FeatureKind.FLASHCARD, FlashcardConstants.DONE_STEP, "");
        return result.say(text);
    }

    private FeatureResult begin(FeatureMessage message, FeatureResult result, ReviewSession session, String before) {
        if (flashcards.cards(message.userId()).isEmpty()) return empty(message, result, FlashcardMessages.NOTHING);
        // Nghỉ lâu quay lại thì không bắt ôn hết một lúc
        int moved = session.weak() || session.left() != ReviewSession.UNLIMITED ? 0
                : reviews.spread(message.userId(), message.today(), FlashcardConstants.MAX_DUE_PER_DAY);
        String welcome = moved == 0 ? before : before
                + FlashcardMessages.WELCOME_BACK.formatted(moved + FlashcardConstants.MAX_DUE_PER_DAY, FlashcardConstants.MAX_DUE_PER_DAY);
        return ask(message, result, session, welcome);
    }

    /** Hỏi thẻ kế tiếp, hết thẻ thì tổng kết. */
    private FeatureResult ask(FeatureMessage message, FeatureResult result, ReviewSession session, String before) {
        var queue = session.finished() ? List.<Flashcard>of() : reviews.queue(message.userId(), session, message.today());
        if (queue.isEmpty()) return finish(message, result, session, before);
        var card = queue.getFirst();
        contexts.open(message.accountId(), FeatureKind.FLASHCARD, FlashcardConstants.ASKED_STEP, session.asking(card.getId()).pack());
        int left = session.left() == ReviewSession.UNLIMITED ? queue.size() : Math.min(session.left(), queue.size());
        return result.say(before + FlashcardMessages.QUESTION.formatted(side(message, card, true), left), FlashcardView.questionButtons(card.getId()));
    }

    /** Mặt hỏi hoặc mặt đáp, theo chiều hỏi của bộ. */
    private String side(FeatureMessage message, Flashcard card, boolean question) {
        boolean reversed = flashcards.decks(message.userId()).stream().anyMatch(d -> d.getId().equals(card.getDeckId()) && d.isReversed());
        return question == reversed ? card.getBack() : card.getFront();
    }

    private FeatureResult finish(FeatureMessage message, FeatureResult result, ReviewSession session, String before) {
        contexts.open(message.accountId(), FeatureKind.FLASHCARD, FlashcardConstants.DONE_STEP, "");
        var today = reviews.history(message.userId()).stream().filter(r -> r.getReviewedOn().equals(message.today())).toList();
        if (!today.isEmpty()) return result.say(before
                + FlashcardMessages.FINISHED.formatted(today.size(), today.stream().filter(r -> r.getGrade() != ReviewGrade.AGAIN)
                .count()));
        if (session.weak()) return result.say(before + FlashcardMessages.NO_WEAK);
        String next = flashcards.cards(message.userId()).stream().min(Comparator.comparing(Flashcard::getDueOn))
                .map(c -> FlashcardView.again(c.getDueOn(), message.today())).orElse(FlashcardMessages.AGAIN_TODAY);
        return result.say(before + FlashcardMessages.NOTHING_DUE.formatted(next));
    }

    // ------------------------------------------------------------------ trong buổi ôn

    @Override
    public Optional<FeatureResult> during(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        Matcher regrade = REGRADE.matcher(said);
        if (regrade.matches()) {
            var grade = ReviewGrade.of(regrade.group(1));
            if (grade.isPresent()) return regrade(message, grade.get());
        }
        if (LEFT.matcher(said).matches()) return Optional.of(status(message));
        if (SPREAD.matcher(said).matches()) return Optional.of(spread(message));
        if (STOP.matcher(said).matches()) {
            contexts.open(message.accountId(), FeatureKind.FLASHCARD, FlashcardConstants.DONE_STEP, "");
            return Optional.of(FeatureResult.of(FlashcardCodes.REVIEW_STOP)
                    .say(FlashcardMessages.STOPPED.formatted(reviews.due(message.userId(), message.today()).total())));
        }
        if (!context.at(FlashcardConstants.ASKED_STEP)) return Optional.empty();
        var session = ReviewSession.unpack(context.value());
        return flashcards.card(message.userId(), session.cardId()).flatMap(card -> answer(message, session, card));
    }

    private Optional<FeatureResult> answer(FeatureMessage message, ReviewSession session, Flashcard card) {
        String said = message.folded();
        var grade = ReviewGrade.of(said);
        if (grade.isPresent()) return Optional.of(grade(message, session, card, grade.get()));
        if (SHOW.matcher(said).matches()) return Optional.of(show(card));
        if (HINT.matcher(said).matches()) {
            String answer = side(message, card, false);
            return Optional.of(FeatureResult.of(FlashcardCodes.REVIEW_HINT)
                    .say(FlashcardMessages.HINT.formatted(answer.substring(0, answer.offsetByCodePoints(0, 1)),
                    answer.codePointCount(0, answer.length()))));
        }
        if (SKIP.matcher(said).matches()) {
            flashcards.change(card, c -> c.setDueOn(message.today().plusDays(1)));
            return Optional.of(ask(message, FeatureResult.of(FlashcardCodes.REVIEW_SKIP), session.oneDone(),
                    FlashcardMessages.SKIPPED.formatted(card.getFront()) + "\n\n"));
        }
        return WRONG.matcher(said).matches() ? Optional.of(FeatureResult.ask(FlashcardMessages.ASK_EDIT.formatted(card.getFront(),
                card.getFront()))) : Optional.empty();
    }

    private FeatureResult show(Flashcard card) {
        return FeatureResult.of(FlashcardCodes.REVIEW_SHOW)
                .say(FlashcardMessages.ANSWER.formatted(card.getFront(), card.getBack(), FlashcardView.example(card)),
                List.of(FlashcardView.gradeButtons(card.getId())));
    }

    private FeatureResult grade(FeatureMessage message, ReviewSession session, Flashcard card, ReviewGrade grade) {
        reviews.grade(card, grade, message.today());
        String said = FlashcardMessages.GRADED.formatted(card.getFront(), card.getBack(), grade.label().toLowerCase(Locale.ROOT),
                FlashcardView.again(card.getDueOn(), message.today()));
        return ask(message, FeatureResult.of(FlashcardCodes.REVIEW_GRADE).with(ResultFields.GRADE, grade.code()), session.oneDone(), said + "\n\n");
    }

    private Optional<FeatureResult> regrade(FeatureMessage message, ReviewGrade grade) {
        return reviews.regrade(message.userId(), grade, message.today())
                .map(c -> FeatureResult.of(FlashcardCodes.REVIEW_REGRADE).with(ResultFields.GRADE, grade.code())
                .say(FlashcardMessages.REGRADED.formatted(c.getFront(), grade.label().toLowerCase(Locale.ROOT),
                        FlashcardView.again(c.getDueOn(), message.today()))));
    }

    private FeatureResult status(FeatureMessage message) {
        var due = reviews.due(message.userId(), message.today());
        return FeatureResult.of(FlashcardCodes.REVIEW_STATUS).say(FlashcardMessages.STATUS.formatted(due.total(), due.old(), due.fresh()));
    }

    private FeatureResult spread(FeatureMessage message) {
        int perDay = Math.max(1, flashcards.decks(message.userId()).stream().findFirst().map(FlashcardDeck::getNewPerDay)
                .orElse(FlashcardConstants.NEW_PER_DAY));
        int moved = reviews.spread(message.userId(), message.today(), perDay);
        return FeatureResult.of(FlashcardCodes.DECK_SPREAD)
                .say(moved == 0 ? FlashcardMessages.SPREAD_NONE.formatted(reviews.due(message.userId(), message.today()).old())
                : FlashcardMessages.SPREAD.formatted(perDay, moved, perDay));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        boolean show = data.startsWith(FlashcardView.SHOW);
        long id = Long.parseLong(data.substring(show ? 1 : 2));
        var card = flashcards.card(message.userId(), id);
        if (card.isEmpty()) return Optional.empty();
        if (show) return Optional.of(show(card.get()));
        var grade = ReviewGrade.values()[Character.digit(data.charAt(1), 10)];
        var session = contexts.current(message.accountId())
                .filter(c -> c.kind() == FeatureKind.FLASHCARD && c.at(FlashcardConstants.ASKED_STEP))
                .map(c -> ReviewSession.unpack(c.value())).orElse(ReviewSession.everything());
        // Bấm lại nút của thẻ vừa chấm là muốn sửa điểm, không phải ôn thêm lượt nữa
        boolean gradedJustNow = session.cardId() != id && card.get().reviewedOn(message.today());
        return gradedJustNow ? regradeIfLast(message, id, grade) : Optional.of(grade(message, session, card.get(), grade));
    }

    private Optional<FeatureResult> regradeIfLast(FeatureMessage message, long id, ReviewGrade grade) {
        boolean last = reviews.history(message.userId()).stream().findFirst().filter(r -> r.getCardId() == id).isPresent();
        return last ? regrade(message, grade) : Optional.of(status(message));
    }
}
