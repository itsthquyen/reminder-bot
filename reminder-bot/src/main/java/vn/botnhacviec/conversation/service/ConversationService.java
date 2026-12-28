package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.IncomingMessageHandler;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

/**
 * Bộ não hội thoại: nhận tin đã chuẩn hóa từ mọi nền tảng, quyết định làm gì và trả lời.
 * Tin trong nhóm chuyển cho {@link GroupConversationService}; bấm nút chuyển cho {@link ReminderButtonService}.
 */
public interface ConversationService extends IncomingMessageHandler {

    /** Câu hỏi nói bằng giọng, chỉ đọc dữ liệu: trả lời luôn. False nếu câu này không phải loại đó. */
    boolean answerSpoken(IncomingMessage msg,String raw);

    OutgoingMessage recognized(AppUser user,long account,boolean voice,String raw,String direction);
}
