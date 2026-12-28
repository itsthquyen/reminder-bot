package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import java.util.Optional;

/** "quay lại chuyện thu chi": mở lại chuyện đang nói trước đó. */
public interface ExpenseTopicService {

    Decision<Optional<OutgoingMessage>> backToTopic(ExpenseSentence turn);
}
