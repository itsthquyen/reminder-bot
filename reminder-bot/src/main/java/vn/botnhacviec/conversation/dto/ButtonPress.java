package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.user.dto.UserContext;

/** Một lượt bấm nút. data là dữ liệu gắn với nút, không bao giờ null. */
public record ButtonPress(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String data) {

    public long account() {
        return ctx.account().getId();
    }

    public boolean inPrivate() {
        return msg.privateChat();
    }

    /** Chạy một câu như người dùng vừa tự gõ, giữ mã của lượt bấm để không ghi hai lần. */
    public IncomingMessage typed(String text) {
        return IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), text)
                .withSourceId(msg.callbackId() == null ? data : msg.callbackId());
    }

    public ChatReply reply(MessageSendingService sender) {
        return new ChatReply(sender, adapter, msg.externalChatId(), account());
    }

    /** Hiện câu trả lời ngắn và gỡ nút khỏi tin cũ. */
    public void answer(String text) {
        adapter.acknowledge(msg, text, text);
    }
}
