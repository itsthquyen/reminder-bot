package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ReceivedFile;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.dto.UserContext;

/** Nhận ảnh, tệp và tin thoại gửi vào chat riêng. */
public interface IncomingFileService {

    /** Đọc hóa đơn trong ảnh vừa gửi. Luôn cho xem trước, chưa ghi sổ. */
    void readLastPhoto(UserContext context, ChatReply reply, ChannelAdapter adapter);

    ReceivedFile receive(UserContext context, IncomingMessage message, ChatReply reply, ChannelAdapter adapter, AssistantService.Out out);
}
