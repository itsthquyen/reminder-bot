package vn.botnhacviec.flashcard.dto;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Lượt ôn đang dở, cất trong ngữ cảnh.
 *
 * @param cardId thẻ đang hỏi, 0 khi chưa hỏi
 * @param left   còn bao nhiêu thẻ thì dừng, UNLIMITED là ôn tới hết
 * @param weak   chỉ ôn thẻ từng quên
 * @param decks  các bộ được chọn, rỗng là mọi bộ đang học
 */
public record ReviewSession(long cardId, int left, boolean weak, List<Long> decks) {

    public static final int UNLIMITED = -1;
    private static final String SEPARATOR = ":";

    public static ReviewSession everything() {
        return new ReviewSession(0, UNLIMITED, false, List.of());
    }

    public String pack() {
        return String.join(SEPARATOR, Long.toString(cardId), Integer.toString(left), Boolean.toString(weak), decks.stream()
                .map(String::valueOf).collect(Collectors.joining(",")));
    }

    public static ReviewSession unpack(String packed) {
        String[] p = packed.split(SEPARATOR, -1);
        if (p.length < 4) return everything();
        return new ReviewSession(Long.parseLong(p[0]), Integer.parseInt(p[1]), Boolean.parseBoolean(p[2]), p[3].isEmpty() ? List.of()
                : Arrays.stream(p[3].split(",")).map(Long::valueOf).toList());
    }

    public ReviewSession asking(long card) {
        return new ReviewSession(card, left, weak, decks);
    }

    public ReviewSession oneDone() {
        return new ReviewSession(0, left == UNLIMITED ? UNLIMITED : left - 1, weak, decks);
    }

    public ReviewSession limit(int cards) {
        return new ReviewSession(cardId, cards, weak, decks);
    }

    public ReviewSession onlyWeak() {
        return new ReviewSession(cardId, left, true, decks);
    }

    /** Danh sách rỗng nghĩa là mọi bộ, nên không cần thêm. */
    public ReviewSession plus(long deck) {
        return decks.isEmpty() ? this : new ReviewSession(cardId, left, weak, Stream.concat(decks.stream(), Stream.of(deck)).distinct().toList());
    }

    public boolean finished() {
        return left == 0;
    }
}
