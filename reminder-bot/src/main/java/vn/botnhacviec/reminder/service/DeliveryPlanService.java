package vn.botnhacviec.reminder.service;

import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.common.dto.Decision;

/** Lần nhắc kế tiếp, và khi nào thì bỏ qua lần này. */
public interface DeliveryPlanService {

    /** Nhắc lặp: tính lần kế tiếp, bỏ các lần đã lỡ nếu máy chủ tắt lâu. */
    Decision<Boolean> planNext(Delivery job);

    /** Đang nghỉ phép, hoặc lần này được bỏ qua. */
    Decision<Boolean> skipIfAway(Delivery job);
}
