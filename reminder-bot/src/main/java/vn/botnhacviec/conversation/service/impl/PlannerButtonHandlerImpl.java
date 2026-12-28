package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.PlannerReplyService;
import vn.botnhacviec.planner.service.PlannerTalkService;

/** Nút của menu /plan. */
@Service
@Order(2)
public class PlannerButtonHandlerImpl implements ButtonHandler {

    private final PlannerReplyService planner;

    public PlannerButtonHandlerImpl(PlannerReplyService planner) {
        this.planner = planner;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.data().startsWith(PlannerTalkService.BUTTON_PREFIX)) return ButtonOutcome.NOT_MINE;
        planner.press(press.ctx(), press.msg(), press.adapter());
        return ButtonOutcome.DONE;
    }
}
