package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.ButtonRouterService;
import java.util.List;
import java.util.Optional;

@Service
public class ButtonRouterServiceImpl implements ButtonRouterService {

    private final List<ButtonHandler> handlers;

    public ButtonRouterServiceImpl(List<ButtonHandler> handlers) {
        this.handlers = handlers;
    }

    @Override
    public Optional<IncomingMessage> press(ButtonPress press) {
        for (var handler : handlers) {
            var outcome = handler.press(press);
            if (outcome.handled()) return Optional.ofNullable(outcome.retype());
        }
        return Optional.empty();
    }
}
