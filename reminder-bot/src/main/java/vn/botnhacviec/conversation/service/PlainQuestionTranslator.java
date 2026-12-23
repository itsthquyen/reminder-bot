package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.dto.UserContext;

/** Đổi vài cách nói tắt sang câu mà bộ xử lý có sẵn hiểu, hoặc trả lời luôn khi không có dữ liệu. */
public interface PlainQuestionTranslator {

    PhraseStep translate(UserContext context, String text);
}
