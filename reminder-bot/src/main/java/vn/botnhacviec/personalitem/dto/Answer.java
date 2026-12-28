package vn.botnhacviec.personalitem.dto;

import java.util.Optional;

/** Kết quả của một bước đọc câu. {@code text} là null khi câu thuộc về phần khác của bot và không cần xét thêm. */
public record Answer(String text) {

    public static Optional<Answer> of(String text) {
        return Optional.of(new Answer(text));
    }

    /** Dừng ở đây, để phần khác của bot trả lời. */
    public static Optional<Answer> notMine() {
        return of(null);
    }
}
