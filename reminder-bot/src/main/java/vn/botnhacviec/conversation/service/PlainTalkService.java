package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;

import java.util.Optional;
/** Câu nhắc việc và câu không tính năng nào nhận: đoán ý chung rồi trả lời. */
public interface PlainTalkService {

    /** Câu bắt đầu bằng giờ có thể chứa trọn một câu tiền nong kèm tên và số tiền, nên phải xét trước phần thu chi. */
    boolean reminds(ReadingTurn t, String text, Optional<Long> linkedDebt);

    /** Không tính năng nào nhận: đoán ý chung của câu. */
    void plainTalk(ReadingTurn t, String text, Optional<Long> linkedDebt);
}
