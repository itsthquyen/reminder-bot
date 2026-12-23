package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.dto.UserContext;

/** Gửi lại ảnh đã lưu. */
public interface PhotoRecallService {

    /** “Gửi lại ảnh thứ hai”. Trả về false nếu câu không hỏi ảnh theo thứ tự. */
    boolean byOrder(UserContext context, String folded, AssistantService.Out out, ChatReply reply);

    /** Ảnh lưu gần nhất. */
    void latest(UserContext context, AssistantService.Out out, ChatReply reply);
}
