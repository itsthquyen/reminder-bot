package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.channel.constants.ItemActionsPatterns;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ItemEditTextPatterns;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.note.service.AssistantService;

/** Nút sửa, xóa dưới một mục và nút xem thêm. */
@Service
@Order(8)
public class ItemButtonHandlerImpl implements ButtonHandler {

    private final ItemEditService edits;
    private final ItemDeletionService deletions;
    private final ShownItemMemoryService shownItems;
    private final AssistantService assistant;
    private final ReminderCommandService reminderCommands;
    private final AssistantOutputService outputs;
    private final MessageSendingService sender;

    public ItemButtonHandlerImpl(ItemEditService edits, ItemDeletionService deletions, ShownItemMemoryService shownItems,
            AssistantService assistant, ReminderCommandService reminderCommands, AssistantOutputService outputs,
            MessageSendingService sender) {
        this.edits = edits;
        this.deletions = deletions;
        this.shownItems = shownItems;
        this.assistant = assistant;
        this.reminderCommands = reminderCommands;
        this.outputs = outputs;
        this.sender = sender;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (press.inPrivate() && editsOrLists(press)) return ButtonOutcome.DONE;
        if (!press.data().startsWith(ItemEditTextPatterns.DELETE_BUTTON)) return ButtonOutcome.NOT_MINE;
        press.answer(press.inPrivate() ? deletions.pressDelete(press.ctx().user(), press.account(), press.data())
                : ConversationMessages.CHI_XAC_NHAN_XOA_TRONG);
        return ButtonOutcome.DONE;
    }

    private boolean editsOrLists(ButtonPress press) {
        var item = ItemActionsPatterns.ACTION.matcher(press.data());
        var more = ItemActionsPatterns.MORE.matcher(press.data());
        if (!item.matches() && !more.matches()) return false;
        press.adapter().acknowledgeTap(press.msg());
        var out = outputs.open(press.reply(sender));
        var user = press.ctx().user();
        if (item.matches()) {
            out.send(edits.selectItem(user, press.account(), item.group(1).equals(ConversationWords.REMINDER),
                    Long.parseLong(item.group(3)), item.group(2).equals(ConversationWords.DELETE)));
            return true;
        }
        shownItems.clear(press.account());
        int offset = Integer.parseInt(more.group(2));
        if (more.group(1).equals(ConversationWords.NOTE)) assistant.list(user, out, offset);
        else reminderCommands.listReminders(user, out, offset);
        return true;
    }
}
