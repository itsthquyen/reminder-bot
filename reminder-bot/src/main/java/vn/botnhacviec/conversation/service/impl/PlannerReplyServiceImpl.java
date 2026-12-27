package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.PlannerReplyService;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.planner.service.PlannerTalkService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.user.dto.UserContext;

@Service
public class PlannerReplyServiceImpl implements PlannerReplyService {

    private final PlannerTalkService planner;
    private final MessageSendingService sender;
    private final TeamService team;

    public PlannerReplyServiceImpl(PlannerTalkService planner, MessageSendingService sender, TeamService team) {
        this.planner = planner;
        this.sender = sender;
        this.team = team;
    }

    @Override
    public boolean said(UserContext user, IncomingMessage message, ChannelAdapter adapter) {
        String text = message.text().strip();
        // Bấm bàn phím ghim nghĩa là đã chuyển sang việc khác, không phải trả lời câu hỏi đang dở
        if (ReplyBuilder.MENU_COMMANDS.containsValue(text) && !text.equals(ReplyBuilder.MENU_COMMANDS.get("plan"))) {
            planner.leave(user, null);
            return false;
        }
        var answer = planner.said(user, null, message.externalChatId(), text, adapter.supportsButtons());
        answer.ifPresent(m -> new ChatReply(sender, adapter, message.externalChatId(), user.account().getId()).send(m));
        return answer.isPresent();
    }

    @Override
    public void press(UserContext user, IncomingMessage callback, ChannelAdapter adapter) {
        String chat = callback.externalChatId();
        var group = callback.privateChat() ? null : team.ensureGroup(callback.channel(), chat, callback.chatTitle(), user.user());
        var screen = planner.pressed(user, group, chat, callback.callbackData());
        if (adapter.supportsButtons() && !screen.fresh()) {
            adapter.refresh(callback, screen.message());
            return;
        }
        adapter.acknowledgeTap(callback);
        new ChatReply(sender, adapter, chat, user.account().getId()).send(screen.message());
    }
}
