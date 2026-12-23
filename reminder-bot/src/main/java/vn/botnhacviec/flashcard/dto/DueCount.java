package vn.botnhacviec.flashcard.dto;

/** Số thẻ còn phải ôn hôm nay. */
public record DueCount(int old, int fresh) {

    public int total() {
        return old + fresh;
    }
}
