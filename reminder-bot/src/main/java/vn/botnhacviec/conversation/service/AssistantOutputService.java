package vn.botnhacviec.conversation.service;

import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.note.service.AssistantService;

/** Kênh trả lời cho trợ lý ghi chú. */
public interface AssistantOutputService {

    /** Gửi chữ (qua MessageSendingService) và gửi ảnh đã lưu. Chat đang khóa thì không gửi gì. */
    AssistantService.Out open(ChatReply reply);
}
