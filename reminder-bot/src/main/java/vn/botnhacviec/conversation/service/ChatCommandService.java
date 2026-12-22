package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.dto.UserContext;

public interface ChatCommandService {

    // ------------------------------------------------------------------ lệnh
    void handleCommand(UserContext ctx, String text, ChatReply reply, IncomingMessage msg, AssistantService.Out out);
}
