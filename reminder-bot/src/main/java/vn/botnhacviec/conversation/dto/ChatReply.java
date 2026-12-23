package vn.botnhacviec.conversation.dto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.MessageSendingService;

/** Gửi trả lời; lỗi gửi chỉ ghi log (không làm hỏng xử lý). */
public record ChatReply(MessageSendingService sender, ChannelAdapter adapter, String chatId, Long accountId) {
    private static final Logger log = LoggerFactory.getLogger(ChatReply.class);

    /** Gửi ảnh vừa vẽ kèm chú thích. Nền tảng không gửi được ảnh thì vẫn gửi phần chữ. */
    public void sendImage(byte[] png, OutgoingMessage caption) {
        try {
            adapter.sendPhoto(chatId, null, png, caption);
        } catch (RuntimeException e) {
            log.warn("Gửi ảnh thất bại tới {} chat {}: {}", adapter.channel(), chatId, e.getMessage());
            send(caption);
        }
    }

    public boolean send(OutgoingMessage m) {
        try {
            sender.send(adapter, chatId, accountId, m);
            return true;
        } catch (RuntimeException e) {
            log.warn("Gửi trả lời thất bại tới {} chat {}: {}", adapter.channel(), chatId, e.getMessage());
            return false;
        }
    }
}
