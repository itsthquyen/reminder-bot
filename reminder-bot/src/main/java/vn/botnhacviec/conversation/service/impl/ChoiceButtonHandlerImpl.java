package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.messaging.service.MessageSendingService;

/** Nút “1 = …” do bot đưa ra: chạy như người dùng tự gõ câu đó. */
@Service
@Order(3)
public class ChoiceButtonHandlerImpl implements ButtonHandler {

    private final ChoicePromptService choices;
    private final UnderstandingService understanding;
    private final AssistantOutputService outputs;
    private final MessageSendingService sender;

    public ChoiceButtonHandlerImpl(ChoicePromptService choices, UnderstandingService understanding,
            AssistantOutputService outputs, MessageSendingService sender) {
        this.choices = choices;
        this.understanding = understanding;
        this.outputs = outputs;
        this.sender = sender;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.data().startsWith(ConversationWords.CHOICE_BUTTON)) return ButtonOutcome.NOT_MINE;
        String chosen = press.inPrivate() ? choices.option(press.account(), press.data()) : null;
        if (chosen == null) {
            press.adapter().acknowledge(press.msg(), ConversationMessages.LUA_CHON_NAY_DA_HET, null);
            return ButtonOutcome.DONE;
        }
        press.adapter().acknowledgeTap(press.msg());
        var reply = press.reply(sender);
        understanding.understand(press.ctx(), press.typed(chosen), reply, outputs.open(reply), chosen);
        return ButtonOutcome.DONE;
    }
}
