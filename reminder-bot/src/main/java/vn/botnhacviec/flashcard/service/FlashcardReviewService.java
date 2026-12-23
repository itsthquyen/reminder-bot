package vn.botnhacviec.flashcard.service;

import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardReview;
import vn.botnhacviec.flashcard.dto.DueCount;
import vn.botnhacviec.flashcard.dto.ReviewSession;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Chọn thẻ tới lượt, chấm điểm và giãn lịch. */
public interface FlashcardReviewService {

    /** Thẻ tới lượt hôm nay theo thứ tự nên hỏi. */
    List<Flashcard> queue(long userId, ReviewSession session, LocalDate today);

    DueCount due(long userId, LocalDate today);

    void grade(Flashcard card, ReviewGrade grade, LocalDate today);

    /** Chấm lại thẻ vừa chấm. */
    Optional<Flashcard> regrade(long userId, ReviewGrade grade, LocalDate today);

    /** Dồn quá nhiều thẻ cũ thì giãn sang các ngày sau. Trả về số thẻ đã dời. */
    int spread(long userId, LocalDate today, int perDay);

    /** Mới nhất trước. */
    List<FlashcardReview> history(long userId);
}
