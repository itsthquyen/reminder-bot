package vn.botnhacviec.flashcard.utils;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.flashcard.constants.FlashcardConstants;
import vn.botnhacviec.flashcard.constants.FlashcardMessages;
import vn.botnhacviec.flashcard.constants.FlashcardPatterns;
import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.domain.Flashcard;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Đọc và viết thẻ ra chữ. */
public final class FlashcardView {

    public static final String SHOW = "S";
    public static final String GRADE = "G";
    private static final String BUTTON = "f:" + FeatureKind.FLASHCARD.key() + ":";

    private FlashcardView() {
    }

    /** “apple = quả táo; borrow = mượn” hoặc mỗi dòng một thẻ. Phần không có dấu bằng thì bỏ qua. */
    public static List<Map.Entry<String, String>> pairs(String text) {
        var pairs = new ArrayList<Map.Entry<String, String>>();
        for (String part : FlashcardPatterns.BETWEEN_CARDS.split(text.strip())) {
            var pair = FlashcardPatterns.PAIR.matcher(part.strip());
            if (pair.matches() && pairs.size() < FlashcardConstants.MAX_PASTED_LINES) pairs.add(new SimpleEntry<>(pair.group(1).strip(),
                    pair.group(2).strip()));
        }
        return pairs;
    }

    public static String line(Flashcard card) {
        return FlashcardMessages.CARD_LINE.formatted(card.getFront(), card.getBack()).strip();
    }

    public static String lines(List<Flashcard> cards) {
        String shown = cards.stream().limit(FlashcardConstants.LISTED)
                .map(c -> FlashcardMessages.CARD_LINE.formatted(c.getFront(), c.getBack())).collect(Collectors.joining());
        return cards.size() <= FlashcardConstants.LISTED ? shown : shown + FlashcardMessages.MORE.formatted(cards.size() - FlashcardConstants.LISTED);
    }

    public static String example(Flashcard card) {
        return card.getExample() == null ? "" : FlashcardMessages.EXAMPLE.formatted(card.getExample());
    }

    public static String again(LocalDate due, LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, due);
        return days <= 0 ? FlashcardMessages.AGAIN_TODAY : FlashcardMessages.AFTER_DAYS.formatted(days);
    }

    public static List<List<Button>> questionButtons(long card) {
        return List.of(List.of(new Button(FlashcardMessages.SHOW_BUTTON, BUTTON + SHOW + card)), gradeButtons(card));
    }

    public static List<Button> gradeButtons(long card) {
        return Arrays.stream(ReviewGrade.values()).map(g -> new Button(g.label(), BUTTON + GRADE + g.ordinal() + card)).toList();
    }
}
