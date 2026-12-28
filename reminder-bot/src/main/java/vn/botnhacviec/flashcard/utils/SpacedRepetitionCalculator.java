package vn.botnhacviec.flashcard.utils;

import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.dto.CardState;

import java.time.LocalDate;

/** Lịch ôn giãn cách theo SM-2: nhớ tốt thì giãn ra, quên thì gặp lại ngay trong ngày. */
public final class SpacedRepetitionCalculator {

    public static final int START_EASE = 250;
    private static final int MIN_EASE = 130;
    private static final int FIRST_INTERVAL = 1;
    private static final int SECOND_INTERVAL = 6;
    private static final int EASY_FIRST_INTERVAL = 4;
    private static final int MAX_INTERVAL = 365;
    private static final int FORGET_PENALTY = 20;
    private static final int HARD_PENALTY = 15;
    private static final int EASY_BONUS = 15;
    private static final double HARD_FACTOR = 1.2;
    private static final double EASY_FACTOR = 1.3;

    private SpacedRepetitionCalculator() {
    }

    public static CardState next(CardState now, ReviewGrade grade, LocalDate today) {
        if (grade == ReviewGrade.AGAIN) return new CardState(today, 0, Math.max(MIN_EASE, now.easePercent() - FORGET_PENALTY), 0, now.lapses() + 1);
        double ease = now.easePercent() / 100.0;
        int base = now.repetitions() == 0 ? FIRST_INTERVAL : now.repetitions() == 1 ? SECOND_INTERVAL
                : (int) Math.round(Math.max(1, now.intervalDays()) * ease);
        int days = switch (grade) {
            case HARD -> Math.max(FIRST_INTERVAL, (int) Math.round(now.intervalDays() * HARD_FACTOR));
            case EASY -> now.repetitions() == 0 ? EASY_FIRST_INTERVAL : (int) Math.round(base * EASY_FACTOR);
            default -> base;
        };
        int nextEase = switch (grade) {
            case HARD -> Math.max(MIN_EASE, now.easePercent() - HARD_PENALTY);
            case EASY -> now.easePercent() + EASY_BONUS;
            default -> now.easePercent();
        };
        days = Math.min(MAX_INTERVAL, days);
        return new CardState(today.plusDays(days), days, nextEase, now.repetitions() + 1, now.lapses());
    }
}
