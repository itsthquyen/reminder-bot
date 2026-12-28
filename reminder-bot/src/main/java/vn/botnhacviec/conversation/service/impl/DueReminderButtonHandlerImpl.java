package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;

/** Nút dưới lời nhắc vừa báo: Xong, hoãn 10 phút, 1 giờ, mai. Xét sau cùng. */
@Service
@Order(Ordered.LOWEST_PRECEDENCE)
public class DueReminderButtonHandlerImpl implements ButtonHandler {

    private final ShownItemMemoryService shownItems;
    private final ReminderButtonService reminders;

    public DueReminderButtonHandlerImpl(ShownItemMemoryService shownItems, ReminderButtonService reminders) {
        this.shownItems = shownItems;
        this.reminders = reminders;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        shownItems.clear(press.account());
        reminders.handle(press.msg(), press.adapter(), press.ctx().user());
        return ButtonOutcome.DONE;
    }
}
