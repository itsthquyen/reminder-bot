package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;
/** Trả lời một câu đã được viết lại theo cách nói quen thuộc. */
public interface SentenceAnswerService {

    void answer(ReadingTurn t, String text);
}
