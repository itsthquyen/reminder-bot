package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.messaging.service.MessageSendingService;

/** Nút của các tính năng trong chat riêng. */
@Service
@Order(5)
public class FeatureButtonHandlerImpl implements ButtonHandler {

    private final FeatureRouterService features;
    private final UnderstandingService understanding;
    private final AssistantOutputService outputs;
    private final MessageSendingService sender;

    public FeatureButtonHandlerImpl(FeatureRouterService features, UnderstandingService understanding,
            AssistantOutputService outputs, MessageSendingService sender) {
        this.features = features;
        this.understanding = understanding;
        this.outputs = outputs;
        this.sender = sender;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.inPrivate() || !press.data().startsWith(FeatureRouterService.BUTTON_PREFIX)) return ButtonOutcome.NOT_MINE;
        var result = features.press(press.ctx(), press.data());
        if (result.isEmpty()) press.adapter().acknowledge(press.msg(), ConversationMessages.LUA_CHON_NAY_DA_HET, null);
        else show(press, result.get());
        return ButtonOutcome.DONE;
    }

    private void show(ButtonPress press, FeatureResult result) {
        if (result.image() != null) {
            press.adapter().acknowledgeTap(press.msg());
            press.reply(sender).sendImage(result.image(), result.reply());
        } else if (result.reply() != null) press.adapter().refresh(press.msg(), result.reply());
        else press.adapter().acknowledgeTap(press.msg());
        if (result.command() == null) return;
        var reply = press.reply(sender);
        understanding.understand(press.ctx(), press.typed(result.command()), reply, outputs.open(reply), result.command());
    }
}
