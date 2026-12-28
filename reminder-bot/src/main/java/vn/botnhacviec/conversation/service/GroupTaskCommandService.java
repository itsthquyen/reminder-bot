package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.AssignedTask;
import vn.botnhacviec.conversation.dto.GroupReply;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

/** Giao, đổi hạn, xong, hủy việc nhóm bằng lệnh. */
public interface GroupTaskCommandService {

    /** Đổi hạn của việc vừa giao. */
    void moveDeadline(UserContext actor,Workspace ws,GroupReply reply,AssignedTask task,String when);

    /** Giao việc cho người được nhắc tên, mỗi người một việc. */
    void assign(String text, int cmdEnd, IncomingMessage msg, UserContext actor, Workspace ws, GroupReply reply);

    /** Đánh dấu xong hoặc hủy theo mã việc. */
    void change(String arg, AppUser actor, Workspace ws, GroupReply reply, boolean done);
}
