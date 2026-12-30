package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.service.EditedMessageService;
import vn.botnhacviec.expense.service.EntryQuickActionService;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.user.dto.UserContext;

/** Chỉ sổ thu chi đổi theo tin đã sửa; lời nhắc và ghi chú có nút Sửa riêng. */
@Service
public class EditedMessageServiceImpl implements EditedMessageService {

    private final EntryQuickActionService entries;
    private final MessageSendingService sender;

    public EditedMessageServiceImpl(EntryQuickActionService entries, MessageSendingService sender) {
        this.entries = entries;
        this.sender = sender;
    }

    @Override
    public void edited(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter) {
        String text = msg.text() == null ? "" : msg.text();
        if (msg.nativeId() == null || text.isBlank() || text.length() > ConversationLimits.MAX_INPUT) return;
        long account = ctx.account().getId();
        entries.edited(ctx.user(), account, msg.nativeId(), text)
                .ifPresent(reply -> new ChatReply(sender, adapter, msg.externalChatId(), account).send(reply));
    }
}
