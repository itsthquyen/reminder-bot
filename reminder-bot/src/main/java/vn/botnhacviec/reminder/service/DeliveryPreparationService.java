package vn.botnhacviec.reminder.service;

import vn.botnhacviec.reminder.dto.Delivery;

/** Chuẩn bị một lần gửi: người nhận, giờ yên lặng, lần kế tiếp, nội dung. */
public interface DeliveryPreparationService {

    /** False khi lời nhắc này chưa hoặc không cần gửi. True thì job đã có tin để gửi. */
    boolean ready(Delivery job);
}
