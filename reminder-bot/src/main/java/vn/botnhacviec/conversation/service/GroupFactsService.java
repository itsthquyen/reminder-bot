package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.user.domain.Workspace;
import java.time.LocalDate;

/** Bot tên gì trong nhóm, và nhóm đang ở ngày nào. */
public interface GroupFactsService {

    /** Người dùng nhắc tới chính bot, không phải thành viên. */
    boolean isBot(Mention m);

    /** Hôm nay theo múi giờ của nhóm. */
    LocalDate today(Workspace ws);

    String botName();
}
