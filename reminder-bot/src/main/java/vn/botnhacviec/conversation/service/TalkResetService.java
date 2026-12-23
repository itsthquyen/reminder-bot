package vn.botnhacviec.conversation.service;

import vn.botnhacviec.user.dto.UserContext;

/** Bỏ những gì đang nói dở. */
public interface TalkResetService {

    /** Người dùng gửi ảnh hoặc tệp: việc đang hỏi dở không còn liên quan. */
    void interrupted(long accountId);

    /** “Quên ngữ cảnh”: bỏ hết, kể cả các lựa chọn đang chờ. */
    void forget(UserContext context);
}
