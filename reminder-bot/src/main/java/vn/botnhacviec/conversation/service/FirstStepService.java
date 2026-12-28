package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;

/** Những việc được xét trước mọi tính năng khác: bản nháp đang chờ, mục cá nhân, thời tiết, dạy bot, lưu ghi chú. */
public interface FirstStepService {

    /** True nếu câu đã được trả lời. */
    boolean handled(ReadingTurn t, String text);
}
