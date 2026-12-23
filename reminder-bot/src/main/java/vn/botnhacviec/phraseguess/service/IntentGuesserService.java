package vn.botnhacviec.phraseguess.service;

import vn.botnhacviec.phraseguess.dto.GuessAnswer;
import vn.botnhacviec.phraseguess.dto.IntentGuess;

import java.util.List;
import java.util.Optional;

/** Đoán ý những câu mà quy tắc không hiểu, bằng mô hình học từ 30.000 câu nói. */
public interface IntentGuesserService {

    /** Các ý có thể, chắc nhất đứng đầu. */
    List<IntentGuess> guess(String text, String topic);

    /** Nên trả lời luôn, hỏi lại hay đưa lựa chọn. Rỗng khi câu không giống việc nào của bot. Không bao giờ tự ghi. */
    Optional<GuessAnswer> answer(String text, String topic);

    /** Câu này gần như chắc chắn không phải việc {@code allowed}, dù quy tắc sắp ghi như vậy. */
    boolean contradicts(String text, List<String> allowed);
}
