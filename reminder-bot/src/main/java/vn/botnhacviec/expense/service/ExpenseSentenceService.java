package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import java.util.Optional;

/** Đọc một câu thu chi: đổi tên khoản, ghi, sửa, hỏi. */
public interface ExpenseSentenceService {

    Decision<Optional<OutgoingMessage>> handleSentence(ExpenseSentence turn);
}
