package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;

/** Xử lý tin nhắn trong nhóm chat (giao việc, tiến độ…). */
public interface GroupConversationService {

    void handle(IncomingMessage msg, ChannelAdapter adapter);
}
