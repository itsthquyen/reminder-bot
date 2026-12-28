package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;
/** Tin trong chat riêng: chữ, ảnh, tệp, giọng nói. */
public interface PrivateMessageService {

    /** @return câu lệnh cần chạy lại từ đầu, rỗng nếu đã trả lời xong */
    Optional<IncomingMessage> typed(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String text);

    /** Ảnh, tệp hoặc giọng nói. */
    void file(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter);
}
