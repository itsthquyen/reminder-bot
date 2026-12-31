package vn.botnhacviec.feature.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;

/** Bot chủ động nhắn cho một người, không phải để trả lời. */
public interface UserNotificationService {

    /** Gửi qua kênh chính, không được thì thử kênh khác. Chat đang khóa PIN thì chỉ báo có tin. */
    boolean send(long userId, OutgoingMessage message);

    /** Như trên, và nhớ là vừa nói về tính năng này để câu trả lời ngay sau đó được hiểu đúng. */
    boolean send(long userId, OutgoingMessage message, FeatureKind kind, String step, String value);

    /** Gửi một tệp qua kênh nào gửi được. Chat đang khóa PIN thì không gửi. */
    boolean sendFile(long userId, String name, byte[] data, String caption);
}
