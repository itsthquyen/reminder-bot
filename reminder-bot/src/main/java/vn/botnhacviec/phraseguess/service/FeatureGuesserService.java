package vn.botnhacviec.phraseguess.service;

import vn.botnhacviec.phraseguess.dto.GuessAnswer;
import vn.botnhacviec.phraseguess.dto.IntentGuess;

import java.util.List;
import java.util.Optional;

/** Đang nói dở một tính năng mà nói theo cách tính năng đó chưa hiểu: đoán xem muốn làm việc gì trong tính năng. */
public interface FeatureGuesserService {

    List<IntentGuess> guess(String feature, String text);

    /**
     * Câu chỉ để xem mà chắc thì chạy luôn, còn lại hỏi kèm tối đa ba câu chuẩn. Rỗng khi không giống việc nào của tính năng.
     *
     * @param lastChance không bộ nào khác hiểu câu này, nên đoán mạnh dạn hơn
     */
    Optional<GuessAnswer> answer(String feature, String text, boolean lastChance);
}
