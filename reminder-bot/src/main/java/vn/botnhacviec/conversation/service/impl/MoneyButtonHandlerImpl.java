package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.expense.service.ExpenseConversationService;

/** Đồng ý hoặc hủy khoản thu chi đang xem trước. */
@Service
@Order(1)
public class MoneyButtonHandlerImpl implements ButtonHandler {

    private final ExpenseConversationService spending;
    private final ConversationMemoryService memory;

    public MoneyButtonHandlerImpl(ExpenseConversationService spending, ConversationMemoryService memory) {
        this.spending = spending;
        this.memory = memory;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.data().startsWith(ConversationWords.SPEND_BUTTON) && !press.data().startsWith(ConversationWords.BATCH_BUTTON)) return ButtonOutcome.NOT_MINE;
        if (!press.inPrivate()) {
            press.answer(ConversationMessages.CHI_XAC_NHAN_TRONG_CHAT);
            return ButtonOutcome.DONE;
        }
        long uid = press.ctx().user().getId();
        String result = spending.confirm(uid, press.account(), press.data());
        memory.touchedBatch(uid, press.account(), result);
        press.answer(result);
        return ButtonOutcome.DONE;
    }
}
