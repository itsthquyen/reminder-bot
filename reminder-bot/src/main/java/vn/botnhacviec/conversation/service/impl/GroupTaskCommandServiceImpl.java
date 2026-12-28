package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.dto.AssignedTask;
import vn.botnhacviec.conversation.service.GroupTaskCommandService;
import vn.botnhacviec.conversation.service.GroupFactsService;
import vn.botnhacviec.conversation.dto.GroupReply;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.conversation.constants.GroupConversationMessages;
import vn.botnhacviec.conversation.constants.GroupConversationPatterns;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Service
public class GroupTaskCommandServiceImpl implements GroupTaskCommandService {

    private final UserService users;
    private final TeamService team;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final GroupFactsService facts;

    public GroupTaskCommandServiceImpl(UserService users, TeamService team, VietnameseTimeParser parser, TimeProvider time,
            ConversationFocusService focus, GroupFactsService facts) {
        this.users = users;
        this.team = team;
        this.parser = parser;
        this.time = time;
        this.focus = focus;
        this.facts = facts;
    }

    private static final Logger log = LoggerFactory.getLogger(GroupTaskCommandServiceImpl.class);

    @Override
    public void moveDeadline(UserContext actor,Workspace ws,GroupReply reply,AssignedTask task,String when) {
        var parsed=parser.parse(GroupConversationMessages.CONG_VIEC.formatted(when),time.nowIn(ws.zone()));
        if(task==null || !parsed.ok() || parsed.recurrence()!=null) {
            reply.send(OutgoingMessage.of(GroupConversationMessages.SAU_KHI_GIAO_VIEC_DUNG));
            return;
        }
        var deadline=parsed.eventAt().atZone(ws.zone()).toInstant();
        var moved=team.reschedule(ws,actor.user(),task.id(),task.deadline(),deadline);
        if(moved.isEmpty()) reply.send(OutgoingMessage.of(GroupConversationMessages.VIEC_DA_DOI_HOAC_BAN));
        else {
            focus.put(actor.account().getId(),ws.getId(),new AssignedTask(task.id(),deadline),time.now().getEpochSecond()+TalkTimeouts.CONTEXT_SECONDS);
            reply.send(OutgoingMessage.of(GroupConversationMessages.DA_DOI_HAN_DEN.formatted(task.id(), moved.get().getTitle(),
                    parsed.eventAt().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")))));
        }
    }

    @Override
    public void assign(String text, int cmdEnd, IncomingMessage msg, UserContext actor, Workspace ws, GroupReply reply) {
        Decision.firstOf(new AssignTurn(text, cmdEnd, msg, actor, ws, reply), true,
                this::readTask, this::findAssignee, this::readDeadline, this::save);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class AssignTurn {
        private final String text;
        private final int cmdEnd;
        private final IncomingMessage msg;
        private final UserContext actor;
        private final Workspace ws;
        private final GroupReply reply;
        private Mention first;
        private String rest;
        private AppUser assignee;
        private ChannelAccount assigneeAcc;
        private ZoneId zone;
        private Instant deadline;
        private String title;

        private AssignTurn(String text, int cmdEnd, IncomingMessage msg, UserContext actor, Workspace ws, GroupReply reply) {
            this.text = text;
            this.cmdEnd = cmdEnd;
            this.msg = msg;
            this.actor = actor;
            this.ws = ws;
            this.reply = reply;
        }
    }

    /** Bỏ phần lệnh và tên người khỏi nội dung việc. */
    private Decision<Boolean> readTask(AssignTurn turn) {
        boolean[] mask = new boolean[turn.text.length()];
        for (int i = 0; i < turn.cmdEnd; i++) {
            mask[i] = true;
        }
        turn.first = null;
        for (Mention m : turn.msg.mentions()) {
            if (m.offset() < turn.cmdEnd || m.offset() + m.length() > turn.text.length()) {
                continue;
            }
            for (int i = m.offset(); i < m.offset() + m.length(); i++) {
                mask[i] = true;
            }
            if (turn.first == null && !facts.isBot(m)) {
                turn.first = m;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < turn.text.length(); i++) {
            sb.append(mask[i] ? ' ' : turn.text.charAt(i));
        }
        turn.rest = sb.toString().replaceAll("\\s+", " ").strip();
        if (turn.rest.isEmpty()) {
            turn.reply.send(OutgoingMessage.of(GroupConversationMessages.GO_GIAO_TEN_VIEC_HAN));
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** Người được giao: người đầu tiên được nhắc tên, không có thì là chính người gõ. */
    private Decision<Boolean> findAssignee(AssignTurn turn) {
        // Người được giao
        if (turn.first == null) {
            turn.assignee = turn.actor.user();
            turn.assigneeAcc = turn.actor.account();
        } else if (turn.first.externalUserId() != null) {
            UserContext u = users.resolveMentioned(turn.msg.channel(), turn.first.externalUserId(), turn.first.displayName());
            turn.assignee = u.user();
            turn.assigneeAcc = u.account();
        } else {
            Optional<ChannelAccount> acc = turn.first.username() == null ? Optional.empty()
                    : users.findByUsername(turn.msg.channel(), turn.first.username());
            if (acc.isEmpty()) {
                turn.reply.send(OutgoingMessage.of(GroupConversationMessages.MINH_CHUA_BIET_NHO_BAN.formatted(turn.first.username())));
                return Decision.of(true);
            }
            turn.assigneeAcc = acc.get();
            turn.assignee = users.find(turn.assigneeAcc.getUserId()).orElseThrow();
        }
        return Decision.next();
    }

    /** Hạn và nội dung. */
    private Decision<Boolean> readDeadline(AssignTurn turn) {
        // Hạn và nội dung
        turn.zone = turn.ws.zone();
        ParseResult p = parser.parse(turn.rest, time.nowIn(turn.zone));
        turn.deadline = null;
        turn.title = turn.rest;
        if (p.ok()) {
            turn.deadline = p.eventAt().atZone(turn.zone).toInstant();
            turn.title = p.content();
        } else if (p.error() == ParseResult.Error.PAST) {
            turn.reply.send(ReplyBuilder.past());
            return Decision.of(true);
        }
        if (turn.title == null || turn.title.isBlank()) {
            turn.reply.send(OutgoingMessage.of(GroupConversationMessages.BAN_CHUA_GHI_NOI_DUNG));
            return Decision.of(true);
        }
        turn.title = Character.toUpperCase(turn.title.charAt(0)) + turn.title.substring(1);
        return Decision.next();
    }

    /** Giao việc và báo vào nhóm. */
    private Decision<Boolean> save(AssignTurn turn) {
        TaskAssignment a = team.assign(turn.ws, turn.actor.user(), turn.assignee, turn.title, turn.deadline);
        focus.put(turn.actor.account().getId(),turn.ws.getId(),new AssignedTask(a.task().getId(),turn.deadline),time.now()
                .getEpochSecond()+TalkTimeouts.CONTEXT_SECONDS);
        log.info("Nhóm {}: giao việc #{} cho người dùng {}", turn.ws.getId(), a.task().getId(), turn.assignee.getId());
        turn.reply.send(TeamReplyBuilder.assigned(a.task(), team.nameOf(turn.assignee.getId()), turn.assigneeAcc.isDmOpen(),
                a.reminders(), facts.botName(), turn.zone, facts.today(turn.ws)));
        return Decision.next();
    }

    @Override
    public void change(String arg, AppUser actor, Workspace ws, GroupReply reply, boolean done) {
        String num = arg.replace("#", "").strip();
        if (!GroupConversationPatterns.CHANGE_PATTERN.matcher(num).matches()) {
            reply.send(OutgoingMessage.of(done ? GroupConversationMessages.GO_XONG_SO_VIEC_VD
                    : GroupConversationMessages.GO_HUYVIEC_SO_VIEC_VD));
            return;
        }
        long id = Long.parseLong(num);
        ChangeOutcome out = done ? team.complete(id, actor, ws.getId()) : team.cancel(id, actor, ws.getId());
        String text = switch (out) {
            case ChangeOutcome.Ok ok -> done ? TeamReplyBuilder.done(ok.task(), team.nameOf(actor.getId())).text()
                    : GroupConversationMessages.DA_HUY.formatted(id, ok.task().getTitle());
            case ChangeOutcome.NotFound n -> GroupConversationMessages.KHONG_CO_VIEC_TRONG_NHOM.formatted(id);
            case ChangeOutcome.Forbidden f -> done
                    ? GroupConversationMessages.CHI_NGUOI_DUOC_GIAO_VIEC
                    : GroupConversationMessages.CHI_NGUOI_GIAO_VIEC_HOAC;
            case ChangeOutcome.AlreadyClosed c -> GroupConversationMessages.VIEC_DA_DONG_ROI.formatted(id);
        };
        reply.send(OutgoingMessage.of(text));
    }
}
