package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.expense.service.EntryQuickActionService;

/** Nút Đổi nhóm, Hoàn tác dưới khoản vừa ghi. */
@Service
@Order(1)
public class EntryButtonHandlerImpl implements ButtonHandler {

    private final EntryQuickActionService entries;

    public EntryButtonHandlerImpl(EntryQuickActionService entries) {
        this.entries = entries;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.data().startsWith(ConversationWords.ENTRY_BUTTON)) return ButtonOutcome.NOT_MINE;
        if (press.inPrivate()) press.adapter().refresh(press.msg(), entries.press(press.ctx().user().getId(), press.data()));
        else press.answer(ConversationMessages.CHI_XAC_NHAN_TRONG_CHAT);
        return ButtonOutcome.DONE;
    }
}
