package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.dto.UserContext;
/** Nhận ảnh, tệp, giọng nói rồi trả lời. */
public interface IncomingMediaService {

    void receive(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter);
}
