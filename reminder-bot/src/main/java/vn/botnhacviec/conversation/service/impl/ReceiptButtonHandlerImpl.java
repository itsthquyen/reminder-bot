package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.conversation.service.IncomingFileService;
import vn.botnhacviec.messaging.service.MessageSendingService;

/** Nút Đọc hóa đơn dưới ảnh vừa lưu. */
@Service
@Order(1)
public class ReceiptButtonHandlerImpl implements ButtonHandler {

    private final IncomingFileService files;
    private final MessageSendingService sender;

    public ReceiptButtonHandlerImpl(IncomingFileService files, MessageSendingService sender) {
        this.files = files;
        this.sender = sender;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.inPrivate() || !press.data().equals(ConversationWords.RECEIPT_BUTTON)) return ButtonOutcome.NOT_MINE;
        press.adapter().acknowledgeTap(press.msg());
        files.readLastPhoto(press.ctx(), press.reply(sender), press.adapter());
        return ButtonOutcome.DONE;
    }
}
