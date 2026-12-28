package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import java.util.Optional;

/** Những việc xét trước khi đọc câu thu chi: góp ý, sổ đang khóa, tin đã xử lý rồi. */
public interface ExpenseGateService {

    Decision<Optional<OutgoingMessage>> beforeTurn(ExpenseSentence turn);
}
