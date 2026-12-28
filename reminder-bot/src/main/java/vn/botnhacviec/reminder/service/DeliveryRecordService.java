package vn.botnhacviec.reminder.service;

import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.reminder.dto.Delivery;

/** Ghi kết quả gửi và đặt lần nhắc kế tiếp. */
public interface DeliveryRecordService {

    Decision<Boolean> record(Delivery job);
}
