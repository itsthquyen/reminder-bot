package vn.botnhacviec.conversation.dto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.OutgoingMessage;

/** Trả lời vào một nhóm chat. Gửi lỗi thì chỉ ghi log. */
public record GroupReply(ChannelAdapter adapter, String chatId) {
    private static final Logger log = LoggerFactory.getLogger(GroupReply.class);

    public void send(OutgoingMessage m) {
        try {
            adapter.send(chatId, m);
        } catch (RuntimeException e) {
            log.warn("Gửi vào nhóm {} lỗi: {}", chatId, e.getMessage());
        }
    }
}
