package vn.botnhacviec.reminder.service;

import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.common.dto.Decision;

/** Gửi lời nhắc lần lượt qua từng kênh. */
public interface DeliverySendingService {

    /** Ghi kết quả từng lần thử vào job; việc nhóm không nhắn riêng được thì nhắc trong nhóm. */
    Decision<Boolean> send(Delivery job);
}
