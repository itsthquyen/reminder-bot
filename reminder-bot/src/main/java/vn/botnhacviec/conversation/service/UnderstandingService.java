package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.dto.UserContext;

/** Đọc hiểu một câu của người dùng: thử lần lượt từng tính năng cho tới khi có bộ hiểu được. */
public interface UnderstandingService {

    /** Gửi câu trả lời của một tính năng, hoặc nhờ bộ có sẵn chạy một câu lệnh chuẩn. */
    void answerFeature(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, FeatureResult result);

    /** Trả lời một câu mới. Câu nhiều việc phải được tách trước khi gọi. */
    void understand(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text);

    /** Trả lời câu đã được viết lại theo cách nói quen thuộc. */
    void answer(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text);
}
