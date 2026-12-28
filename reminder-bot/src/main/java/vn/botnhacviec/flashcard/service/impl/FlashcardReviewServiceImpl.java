package vn.botnhacviec.flashcard.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardDeck;
import vn.botnhacviec.flashcard.domain.FlashcardReview;
import vn.botnhacviec.flashcard.dto.DueCount;
import vn.botnhacviec.flashcard.dto.ReviewSession;
import vn.botnhacviec.flashcard.repository.FlashcardReviewRepository;
import vn.botnhacviec.flashcard.service.FlashcardReviewService;
import vn.botnhacviec.flashcard.service.FlashcardService;
import vn.botnhacviec.flashcard.utils.SpacedRepetitionCalculator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class FlashcardReviewServiceImpl implements FlashcardReviewService {

    private final FlashcardService flashcards;
    private final FlashcardReviewRepository reviews;
    private final TimeProvider time;

    public FlashcardReviewServiceImpl(FlashcardService flashcards, FlashcardReviewRepository reviews, TimeProvider time) {
        this.flashcards = flashcards;
        this.reviews = reviews;
        this.time = time;
    }

    /** Bộ được gọi tên thì ôn cả khi đang tạm dừng. */
    private Map<Long, FlashcardDeck> decks(long userId, List<Long> chosen) {
        return flashcards.decks(userId).stream().filter(d -> chosen.isEmpty() ? !d.isPaused() : chosen.contains(d.getId()))
                .collect(Collectors.toMap(FlashcardDeck::getId, Function.identity()));
    }

    private static boolean overdue(Flashcard card, LocalDate today) {
        return !card.isNew() && !card.getDueOn().isAfter(today);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flashcard> queue(long userId, ReviewSession session, LocalDate today) {
        var decks = decks(userId, session.decks());
        var all = flashcards.cards(userId).stream().filter(c -> decks.containsKey(c.getDeckId())).toList();
        if (session.weak()) return all.stream().filter(c -> c.getLapses() > 0 && (overdue(c, today) || !c.reviewedOn(today)))
                .sorted(Comparator.comparing(Flashcard::getLastReviewedAt)).toList();
        // Thẻ cũ trước, rồi thẻ mới, sau cùng là thẻ vừa quên trong hôm nay
        var old = all.stream().filter(c -> overdue(c, today) && !c.reviewedOn(today)).sorted(Comparator.comparing(Flashcard::getDueOn)).toList();
        var forgotten = all.stream().filter(c -> overdue(c, today) && c.reviewedOn(today)).sorted(Comparator.comparing(Flashcard::getLastReviewedAt)).toList();
        var queue = new ArrayList<>(old);
        queue.addAll(fresh(all, decks, session.left(), today));
        queue.addAll(forgotten);
        return queue;
    }

    /** Thẻ mới còn được học hôm nay của từng bộ. Người dùng xin nhiều hơn mức thường ngày thì cho đủ. */
    private static List<Flashcard> fresh(List<Flashcard> all, Map<Long, FlashcardDeck> decks, int asked, LocalDate today) {
        var result = new ArrayList<Flashcard>();
        for (var deck : decks.values()) {
            long learned = all.stream().filter(c -> c.getDeckId().equals(deck.getId()) && today.equals(c.getIntroducedOn())).count();
            long allowed = Math.max(Math.max(0, deck.getNewPerDay() - learned), asked);
            all.stream().filter(c -> c.getDeckId().equals(deck.getId()) && c.isNew() && !c.getDueOn().isAfter(today)).limit(allowed).forEach(result::add);
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public DueCount due(long userId, LocalDate today) {
        var queue = queue(userId, ReviewSession.everything(), today);
        int fresh = (int) queue.stream().filter(Flashcard::isNew).count();
        return new DueCount(queue.size() - fresh, fresh);
    }

    @Override
    public void grade(Flashcard card, ReviewGrade grade, LocalDate today) {
        reviews.save(new FlashcardReview(card.getUserId(), card.getId(), grade, today, card.state()));
        flashcards.change(card, c -> {
            c.apply(SpacedRepetitionCalculator.next(c.state(), grade, today));
            c.reviewed(today, time.now().toEpochMilli());
        });
    }

    @Override
    public Optional<Flashcard> regrade(long userId, ReviewGrade grade, LocalDate today) {
        var last = reviews.findFirstByUserIdOrderByIdDesc(userId).filter(r -> r.getReviewedOn().equals(today));
        if (last.isEmpty()) return Optional.empty();
        var card = flashcards.card(userId, last.get().getCardId());
        card.ifPresent(c -> flashcards.change(c, x -> x.apply(SpacedRepetitionCalculator.next(last.get().before(), grade, today))));
        last.get().setGrade(grade);
        reviews.save(last.get());
        return card;
    }

    @Override
    public int spread(long userId, LocalDate today, int perDay) {
        var active = decks(userId, List.of());
        var old = flashcards.cards(userId).stream().filter(c -> active.containsKey(c.getDeckId()) && overdue(c, today))
                .sorted(Comparator.comparing(Flashcard::getDueOn)).toList();
        for (int i = perDay; i < old.size(); i++) {
            LocalDate day = today.plusDays(i / perDay);
            flashcards.change(old.get(i), c -> c.setDueOn(day));
        }
        return Math.max(0, old.size() - perDay);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlashcardReview> history(long userId) {
        return reviews.findByUserIdOrderByIdDesc(userId);
    }
}
