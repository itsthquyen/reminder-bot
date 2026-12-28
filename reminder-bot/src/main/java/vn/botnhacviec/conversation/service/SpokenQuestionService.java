package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessage;
/** Câu hỏi nói bằng giọng, chỉ đọc dữ liệu nên trả lời luôn không cần xác nhận. */
public interface SpokenQuestionService {

    /** False nếu câu này không phải loại đó. */
    boolean answerSpoken(IncomingMessage msg, String raw);
}
