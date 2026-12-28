package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.GroupFeatureReplyService;
import vn.botnhacviec.feature.service.GroupFeatureRouter;

/** Nút của các tính năng nhóm. */
@Service
@Order(4)
public class GroupFeatureButtonHandlerImpl implements ButtonHandler {

    private final GroupFeatureReplyService features;

    public GroupFeatureButtonHandlerImpl(GroupFeatureReplyService features) {
        this.features = features;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (press.inPrivate() || !press.data().startsWith(GroupFeatureRouter.BUTTON_PREFIX)) return ButtonOutcome.NOT_MINE;
        features.press(press.msg(), press.adapter());
        return ButtonOutcome.DONE;
    }
}
