package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.GroupReply;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

/** Câu nói thường trong nhóm khi gọi đích danh bot: giao việc, hỏi tiến độ, dời hạn. */
public interface GroupTalkService {

    void speak(IncomingMessage msg, String plain, UserContext actor, Workspace ws, GroupReply reply);
}
