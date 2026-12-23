package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;

/** Gửi câu trả lời của các tính năng nhóm ra nhóm chat. */
public interface GroupFeatureReplyService {

    /** spoken là câu đã bỏ phần gọi tên bot, null nếu không gọi bot. Trả về true nếu có tính năng đã trả lời. */
    boolean answer(IncomingMessage message, String spoken, ChannelAdapter adapter);

    void press(IncomingMessage callback, ChannelAdapter adapter);
}
