package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.messaging.utils.ReplyBuilder;

/** Nút menu và nút làm thử: chạy như người dùng tự gõ câu lệnh. */
@Service
@Order(7)
public class MenuButtonHandlerImpl implements ButtonHandler {

    @Override
    public ButtonOutcome press(ButtonPress press) {
        String command = press.inPrivate() ? ReplyBuilder.tapped(press.data()) : null;
        if (command == null) return ButtonOutcome.NOT_MINE;
        press.adapter().acknowledgeTap(press.msg());
        var msg = press.msg();
        return ButtonOutcome.retype(IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), command));
    }
}
