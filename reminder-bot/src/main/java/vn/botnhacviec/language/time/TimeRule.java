package vn.botnhacviec.language.time;

/** Một cách nói về thời gian. Luật tìm phần của mình trong câu, đánh dấu đã dùng rồi điền vào bản nháp. */
@FunctionalInterface
public interface TimeRule {

    void read(Sentence sentence, TimeDraft draft);
}
