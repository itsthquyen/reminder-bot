package vn.botnhacviec.conversation.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.AssignedTask;
import vn.botnhacviec.conversation.service.GroupTalkService;
import vn.botnhacviec.conversation.service.GroupTaskCommandService;
import vn.botnhacviec.conversation.service.GroupFactsService;
import vn.botnhacviec.conversation.dto.GroupReply;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.GroupConversationMessages;
import vn.botnhacviec.conversation.constants.GroupConversationPatterns;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.service.GroupFeatureReplyService;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.planner.service.PlannerTalkService;
import vn.botnhacviec.team.domain.ShareLink;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;

import java.util.Locale;

@Service
public class GroupConversationServiceImpl implements GroupConversationService {
    @Autowired
    @Lazy
    private PlannerTalkService planner;

    private final UserService users;
    private final TeamService team;
    private final TelegramProperties telegram;
    private final ConversationFocusService focus;
    private final GroupFeatureReplyService features;
    private final GroupFactsService facts;
    private final GroupTaskCommandService groupTasks;
    private final GroupTalkService groupTalk;

    public GroupConversationServiceImpl(UserService users, TeamService team, TelegramProperties telegram,ConversationFocusService focus,GroupFeatureReplyService features, GroupFactsService facts, GroupTaskCommandService groupTasks, GroupTalkService groupTalk) {
        this.groupTalk = groupTalk;
        this.groupTasks = groupTasks;
        this.facts = facts;
        this.features = features;
        this.focus=focus;
        this.users = users;
        this.team = team;
        this.telegram = telegram;
    }

    @Override
    public void handle(IncomingMessage msg, ChannelAdapter adapter) {
        Decision.firstOf(new GroupMessageTurn(msg, adapter), true,
                this::addressedToBot, this::readCommand, this::runCommand);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class GroupMessageTurn {
        private final IncomingMessage msg;
        private final ChannelAdapter adapter;
        private boolean command;
        private String spoken;
        private String cmd;
        private String arg;

        private GroupMessageTurn(IncomingMessage msg, ChannelAdapter adapter) {
            this.msg = msg;
            this.adapter = adapter;
        }
    }

    /** Ngoài các tính năng nhóm, chỉ phản hồi lệnh hoặc câu gọi đích danh bot. */
    private Decision<Boolean> addressedToBot(GroupMessageTurn turn) {
        if (turn.msg.event() == IncomingMessage.Event.BOT_REMOVED) {
            team.deactivate(turn.msg.channel(), turn.msg.externalChatId());
            return Decision.of(true);
        }
        turn.command = turn.msg.text() != null && turn.msg.text().startsWith("/");
        turn.spoken = turn.command || turn.msg.event() == IncomingMessage.Event.BOT_ADDED ? null : addressed(turn.msg);
        boolean talk = turn.msg.event() != IncomingMessage.Event.BOT_ADDED && !turn.command;
        // Ngoài các tính năng nhóm, chỉ phản hồi lệnh hoặc câu gọi đích danh bot
        if (talk && (features.answer(turn.msg, turn.spoken, turn.adapter) || turn.spoken == null)) return Decision.of(true);
        return Decision.next();
    }

    /** Tách lệnh và phần sau lệnh. */
    private Decision<Boolean> readCommand(GroupMessageTurn turn) {
        turn.cmd = "";
        turn.arg = "";
        if (turn.command) {
            String[] parts = turn.msg.text().strip().split("\\s+", 2);
            turn.cmd = parts[0].substring(1).toLowerCase(Locale.ROOT);
            int at = turn.cmd.indexOf('@');
            if (at >= 0) {
                String target = turn.cmd.substring(at + 1);
                String me = telegram.username();
                if (me != null && !me.isBlank() && !target.equalsIgnoreCase(me)) {
                    return Decision.of(true); // lệnh gửi cho bot khác trong nhóm
                }
                turn.cmd = turn.cmd.substring(0, at);
            }
            turn.arg = parts.length > 1 ? parts[1].strip() : "";
        }
        return Decision.next();
    }

    /** Chào khi mới vào nhóm, nghe câu nói thường, hoặc chạy lệnh. */
    private Decision<Boolean> runCommand(GroupMessageTurn turn) {
        UserContext actor = users.resolve(turn.msg);
        Workspace ws = team.ensureGroup(turn.msg.channel(), turn.msg.externalChatId(), turn.msg.chatTitle(), actor.user());
        GroupReply reply = new GroupReply(turn.adapter, turn.msg.externalChatId());

        if (turn.msg.event() == IncomingMessage.Event.BOT_ADDED) {
            reply.send(OutgoingMessage.of(GroupConversationMessages.CHAO_CA_NHOM.formatted(ws.getName(), TeamReplyBuilder.groupHelp(facts.botName()))));
            return Decision.of(true);
        }
        if (turn.spoken != null) {
            groupTalk.speak(turn.msg, turn.spoken, actor, ws, reply);
            return Decision.of(true);
        }
        switch (turn.cmd) {
            case ConversationWords.PLAN -> planner.said(actor, ws, turn.msg.externalChatId(), turn.arg, turn.adapter.supportsButtons()).ifPresent(reply::send);
            case ConversationWords.START, ConversationWords.HELP, ConversationWords.HUONGDAN -> reply.send(OutgoingMessage.of(TeamReplyBuilder.groupHelp(facts.botName())));
            case "doi_han" -> {
                groupTasks.moveDeadline(actor,ws,reply,focus.get(actor.account().getId(),ws.getId(),AssignedTask.class),turn.arg);
            }
            case ConversationWords.GIAO -> groupTasks.assign(turn.msg.text(), turn.msg.text().indexOf(' ') < 0 ? turn.msg.text().length() : turn.msg.text().indexOf(' '), turn.msg, actor, ws, reply);
            case ConversationWords.TIENDO, ConversationWords.PROGRESS -> reply.send(TeamReplyBuilder.progress(team.progress(ws.getId()), team::nameOf,
                    ws.zone(), facts.today(ws)));
            case ConversationWords.XONG, ConversationWords.DONE -> groupTasks.change(turn.arg, actor.user(), ws, reply, true);
            case ConversationWords.HUYVIEC -> groupTasks.change(turn.arg, actor.user(), ws, reply, false);
            case ConversationWords.WEB -> {
                ShareLink link = team.createShareLink(ws.getId(), actor.user().getId());
                reply.send(OutgoingMessage.of(GroupConversationMessages.XEM_TIEN_DO_NHOM_TREN.formatted(team.shareUrl(link))));
            }
            default -> reply.send(OutgoingMessage.of(GroupConversationMessages.LENH_DUNG_KHI_NHAN_RIENG.formatted(turn.cmd)));
        }
        return Decision.next();
    }

    /** Câu gọi đích danh bot, phần gọi tên thay bằng khoảng trắng để vị trí @tên không đổi. Null nếu không gọi bot. */
    private String addressed(IncomingMessage msg) {
        String text = msg.text();
        if (text == null || text.isBlank() || text.length() > ConversationLimits.MAX_GROUP_TEXT) return null;
        boolean called = false;
        var plain = new StringBuilder(text);
        for (Mention m : msg.mentions()) {
            if (!facts.isBot(m) || m.offset() < 0 || m.offset() + m.length() > text.length()) continue;
            for (int i = m.offset(); i < m.offset() + m.length(); i++) plain.setCharAt(i, ' ');
            called = true;
        }
        var call = GroupConversationPatterns.CALL.matcher(plain);
        if (call.find()) {
            for (int i = 0; i < call.end(); i++) plain.setCharAt(i, ' ');
            called = true;
        }
        return called ? plain.toString() : null;
    }

}
