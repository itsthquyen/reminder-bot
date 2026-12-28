package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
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

    private static final Logger log = LoggerFactory.getLogger(GroupConversationServiceImpl.class);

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
            reply.send(OutgoingMessage.of(GroupConversationMessages.DA_DOI_HAN_DEN.formatted(task.id(), moved.get().getTitle(), parsed.eventAt().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")))));
        }
    }

    @Override
    public void assign(String text, int cmdEnd, IncomingMessage msg, UserContext actor, Workspace ws, GroupReply reply) {
        boolean[] mask = new boolean[text.length()];
        for (int i = 0; i < cmdEnd; i++) {
            mask[i] = true;
        }
        Mention first = null;
        for (Mention m : msg.mentions()) {
            if (m.offset() < cmdEnd || m.offset() + m.length() > text.length()) {
                continue;
            }
            for (int i = m.offset(); i < m.offset() + m.length(); i++) {
                mask[i] = true;
            }
            if (first == null && !facts.isBot(m)) {
                first = m;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append(mask[i] ? ' ' : text.charAt(i));
        }
        String rest = sb.toString().replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) {
            reply.send(OutgoingMessage.of(GroupConversationMessages.GO_GIAO_TEN_VIEC_HAN));
            return;
        }

        // Người được giao
        AppUser assignee;
        ChannelAccount assigneeAcc;
        if (first == null) {
            assignee = actor.user();
            assigneeAcc = actor.account();
        } else if (first.externalUserId() != null) {
            UserContext u = users.resolveMentioned(msg.channel(), first.externalUserId(), first.displayName());
            assignee = u.user();
            assigneeAcc = u.account();
        } else {
            Optional<ChannelAccount> acc = first.username() == null ? Optional.empty()
                    : users.findByUsername(msg.channel(), first.username());
            if (acc.isEmpty()) {
                reply.send(OutgoingMessage.of(GroupConversationMessages.MINH_CHUA_BIET_NHO_BAN.formatted(first.username())));
                return;
            }
            assigneeAcc = acc.get();
            assignee = users.find(assigneeAcc.getUserId()).orElseThrow();
        }

        // Hạn và nội dung
        ZoneId zone = ws.zone();
        ParseResult p = parser.parse(rest, time.nowIn(zone));
        Instant deadline = null;
        String title = rest;
        if (p.ok()) {
            deadline = p.eventAt().atZone(zone).toInstant();
            title = p.content();
        } else if (p.error() == ParseResult.Error.PAST) {
            reply.send(ReplyBuilder.past());
            return;
        }
        if (title == null || title.isBlank()) {
            reply.send(OutgoingMessage.of(GroupConversationMessages.BAN_CHUA_GHI_NOI_DUNG));
            return;
        }
        title = Character.toUpperCase(title.charAt(0)) + title.substring(1);

        TaskAssignment a = team.assign(ws, actor.user(), assignee, title, deadline);
        focus.put(actor.account().getId(),ws.getId(),new AssignedTask(a.task().getId(),deadline),time.now().getEpochSecond()+TalkTimeouts.CONTEXT_SECONDS);
        log.info("Nhóm {}: giao việc #{} cho người dùng {}", ws.getId(), a.task().getId(), assignee.getId());
        reply.send(TeamReplyBuilder.assigned(a.task(), team.nameOf(assignee.getId()), assigneeAcc.isDmOpen(),
                a.reminders(), facts.botName(), zone, facts.today(ws)));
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
