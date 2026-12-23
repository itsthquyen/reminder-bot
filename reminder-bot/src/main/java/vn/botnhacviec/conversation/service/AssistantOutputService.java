package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.note.service.AssistantService;

/** Kênh trả lời cho trợ lý ghi chú. */
public interface AssistantOutputService {

    /** Gửi chữ (qua MessageSendingService) và gửi ảnh đã lưu. Chat đang khóa thì không gửi gì. */
    AssistantService.Out open(ChannelAdapter adapter, String chatId, Long accountId);
}
