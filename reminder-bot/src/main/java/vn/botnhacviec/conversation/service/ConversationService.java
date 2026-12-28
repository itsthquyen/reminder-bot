package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessageHandler;

/**
 * Bộ não hội thoại: nhận tin đã chuẩn hóa từ mọi nền tảng, quyết định làm gì và trả lời.
 * Tin trong nhóm chuyển cho {@link GroupConversationService}; bấm nút chuyển cho {@link ReminderButtonService}.
 */
public interface ConversationService extends IncomingMessageHandler {

}
