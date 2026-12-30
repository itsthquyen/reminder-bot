package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.dto.UserContext;

/** Người dùng sửa một tin đã gửi trong chat riêng. */
public interface EditedMessageService {

    void edited(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter);
}
