package vn.botnhacviec.flashcard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.flashcard.constants.FlashcardCodes;
import vn.botnhacviec.flashcard.constants.FlashcardConstants;
import vn.botnhacviec.flashcard.constants.FlashcardMessages;
import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardReview;
import vn.botnhacviec.flashcard.service.FlashcardReportReader;
import vn.botnhacviec.flashcard.service.FlashcardReviewService;
import vn.botnhacviec.flashcard.service.FlashcardService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Collectors;

import static vn.botnhacviec.flashcard.constants.FlashcardPatterns.*;

@Service
public class FlashcardReportReaderImpl implements FlashcardReportReader {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int PERCENT = 100;

    private final FlashcardService flashcards;
    private final FlashcardReviewService reviews;

    public FlashcardReportReaderImpl(FlashcardService flashcards, FlashcardReviewService reviews) {
        this.flashcards = flashcards;
        this.reviews = reviews;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message) {
        String said = message.folded();
        var report = FeatureResult.of(FlashcardCodes.REVIEW_REPORT);
        if (WEEK.matcher(said).matches()) return Optional.of(report.with(ResultFields.RANGE, "week").say(week(message)));
        if (WEAK.matcher(said).matches()) return Optional.of(report.with(ResultFields.FIELD, "weak").say(weak(message)));
        if (STREAK.matcher(said).matches()) return Optional.of(report.with(ResultFields.FIELD, "streak").say(streak(message)));
        return FINISH.matcher(said).matches() ? Optional.of(report.with(ResultFields.FIELD, "finish_date").say(finish(message))) : Optional.empty();
    }

    private String week(FeatureMessage message) {
        LocalDate monday = message.today().with(DayOfWeek.MONDAY);
        var week = reviews.history(message.userId()).stream().filter(r -> !r.getReviewedOn().isBefore(monday)).toList();
        if (week.isEmpty()) return FlashcardMessages.WEEK_NONE;
        long learned = flashcards.cards(message.userId()).stream().filter(c -> c.getIntroducedOn() != null && !c.getIntroducedOn().isBefore(monday)).count();
        long remembered = week.stream().filter(r -> r.getGrade() != ReviewGrade.AGAIN).count();
        return FlashcardMessages.WEEK.formatted(learned, week.size(), Math.round((double) remembered * PERCENT / week.size()));
    }

    private String weak(FeatureMessage message) {
        String lines = flashcards.cards(message.userId()).stream().filter(c -> c.getLapses() > 0)
                .sorted(Comparator.comparingInt(Flashcard::getLapses).reversed()).limit(FlashcardConstants.WEAK_LISTED)
                .map(c -> FlashcardMessages.WEAK_LINE.formatted(c.getFront(), c.getBack(), c.getLapses())).collect(Collectors.joining());
        return lines.isEmpty() ? FlashcardMessages.NO_WEAK : FlashcardMessages.WEAK.formatted(lines);
    }

    /** Hôm nay chưa ôn thì vẫn tính chuỗi tới hôm qua. */
    private String streak(FeatureMessage message) {
        var days = reviews.history(message.userId()).stream().map(FlashcardReview::getReviewedOn).collect(Collectors.toSet());
        LocalDate day = days.contains(message.today()) ? message.today() : message.today().minusDays(1);
        int streak = 0;
        while (days.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak == 0 ? FlashcardMessages.STREAK_NONE : FlashcardMessages.STREAK.formatted(streak);
    }

    private String finish(FeatureMessage message) {
        var deck = flashcards.currentDeck(message.userId());
        long left = flashcards.cards(deck).stream().filter(Flashcard::isNew).count();
        if (left == 0) return FlashcardMessages.FINISH_DONE.formatted(deck.getName());
        int perDay = Math.max(1, deck.getNewPerDay());
        return FlashcardMessages.FINISH.formatted(deck.getName(), left, perDay, DAY.format(message.today().plusDays((left - 1) / perDay)));
    }
}
