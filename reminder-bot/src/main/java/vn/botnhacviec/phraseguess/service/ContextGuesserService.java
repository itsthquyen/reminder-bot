package vn.botnhacviec.phraseguess.service;

import vn.botnhacviec.phraseguess.dto.ContextGuess;

import java.util.Collection;
import java.util.Optional;

/** Đoán câu nói tiếp muốn làm gì, dựa trên cả câu lẫn hoàn cảnh. Học từ corpus/context-talk. */
public interface ContextGuesserService {

    /**
     * @param state hoàn cảnh, ví dụ “last=R”, “topic=A”; rỗng thì không đoán
     * @param topic chi tiết của chủ đề đang nói, ví dụ nhóm chi của hạn mức; rỗng nếu không có
     */
    Optional<ContextGuess> guess(String text, Collection<String> state, String topic);
}
