package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.TeachingButtonService;
import vn.botnhacviec.expense.service.ExpenseConversationService;

/** Nút dạy bot câu mới. */
@Service
@Order(6)
public class TeachingButtonHandlerImpl implements ButtonHandler {

    private final ExpenseConversationService spending;
    private final TeachingButtonService teaching;
    private final PhraseTeachingService coach;

    public TeachingButtonHandlerImpl(ExpenseConversationService spending, TeachingButtonService teaching,
            PhraseTeachingService coach) {
        this.spending = spending;
        this.teaching = teaching;
        this.coach = coach;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        // Từ đây trở đi là nút của việc khác, nên bỏ khoản tiền và bài dạy đang dở
        spending.clear(press.account());
        var taught = teaching.press(press.ctx(), press.inPrivate(), press.data());
        if (taught.isPresent()) {
            press.answer(taught.get());
            return ButtonOutcome.DONE;
        }
        coach.clear(press.account());
        return ButtonOutcome.NOT_MINE;
    }
}
