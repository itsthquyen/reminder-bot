package vn.botnhacviec.flashcard.dto;

import java.time.LocalDate;

/** Tình trạng ghi nhớ của một thẻ: bao giờ gặp lại, giãn cách và độ dễ. */
public record CardState(LocalDate dueOn, int intervalDays, int easePercent, int repetitions, int lapses) {

    private static final String SEPARATOR = ";";

    public String pack() {
        return String.join(SEPARATOR, dueOn.toString(), Integer.toString(intervalDays), Integer.toString(easePercent),
                Integer.toString(repetitions), Integer.toString(lapses));
    }

    public static CardState unpack(String packed) {
        String[] p = packed.split(SEPARATOR);
        return new CardState(LocalDate.parse(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]));
    }
}
