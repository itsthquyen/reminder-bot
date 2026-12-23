package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;

/** Bot chủ động nhắn cho một người, không phải để trả lời. */
public interface UserNotificationService {

    /** Gửi qua kênh chính, không được thì thử kênh khác. Chat đang khóa PIN thì chỉ báo có tin. */
    boolean send(long userId, OutgoingMessage message);
}
