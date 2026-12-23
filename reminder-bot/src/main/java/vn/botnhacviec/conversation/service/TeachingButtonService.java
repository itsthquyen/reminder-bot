package vn.botnhacviec.conversation.service;

import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Các nút dạy bot câu mới và chia sẻ câu bot chưa hiểu. */
public interface TeachingButtonService {

    /** Lời đáp cho nút vừa bấm; rỗng nếu nút không thuộc nhóm này. */
    Optional<String> press(UserContext context, boolean privateChat, String data);
}
