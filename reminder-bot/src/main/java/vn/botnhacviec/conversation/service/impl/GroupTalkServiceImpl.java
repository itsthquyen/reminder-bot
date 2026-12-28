package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.GroupConversationMessages;
import vn.botnhacviec.conversation.constants.GroupConversationPatterns;
import vn.botnhacviec.conversation.dto.AssignedTask;
import vn.botnhacviec.conversation.dto.GroupReply;
import vn.botnhacviec.conversation.service.GroupFactsService;
import vn.botnhacviec.conversation.service.GroupTalkService;
import vn.botnhacviec.conversation.service.GroupTaskCommandService;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class GroupTalkServiceImpl implements GroupTalkService {

    private final UserService users;
    private final TeamService team;
    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final GroupFactsService facts;
    private final GroupTaskCommandService groupTasks;

    public GroupTalkServiceImpl(UserService users, TeamService team, TimeProvider time, ConversationFocusService focus,
            GroupFactsService facts, GroupTaskCommandService groupTasks) {
        this.users = users;
        this.team = team;
        this.time = time;
        this.focus = focus;
        this.facts = facts;
        this.groupTasks = groupTasks;
    }

    @Override
    public void speak(IncomingMessage msg, String plain, UserContext actor, Workspace ws, GroupReply reply) {
        Decision.firstOf(new GroupTalk(msg, plain, actor, ws, reply), true,
                this::assignTask, this::helpOrLink, this::askProgress, this::changeDeadline, this::finishTask);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class GroupTalk {
        private final IncomingMessage msg;
        private final String plain;
        private final UserContext actor;
        private final Workspace ws;
        private final GroupReply reply;
        private List<Mention> named;
        private String s;
        private String f;
        private List<Task> open;
        private Long who;

        private GroupTalk(IncomingMessage msg, String plain, UserContext actor, Workspace ws, GroupReply reply) {
            this.msg = msg;
            this.plain = plain;
            this.actor = actor;
            this.ws = ws;
            this.reply = reply;
        }
    }

    /** "@Nam làm slide trước thứ 6". */
    private Decision<Boolean> assignTask(GroupTalk turn) {
        turn.named = turn.msg.mentions().stream().filter(m -> !facts.isBot(m)).toList();
        var words = new StringBuilder(turn.plain);
        for (Mention m : turn.named) for (int i = m.offset(); i < m.offset() + m.length() && i < words.length(); i++) words.setCharAt(i, ' ');
        // Câu không còn @tên nào, dùng để hiểu ý. Giao việc thì dùng plain vì cần vị trí @tên.
        turn.s = GroupConversationPatterns.NHE_NHA_VAY_THE.matcher(
                GroupConversationPatterns.ENDING_PUNCTUATION.matcher(TextNormalizer.nfc(words.toString()).replaceAll("\\s+", " ").strip())
                .replaceFirst("")).replaceAll("").strip();
        turn.f = ChatLanguage.fold(turn.s);
        var assign = GroupConversationPatterns.ASSIGN.matcher(turn.plain);
        if (assign.find()) {
            if (turn.named.isEmpty() && !GroupConversationPatterns.NHO_HAY_GIUP_MINH.matcher(turn.f).matches()) {
                turn.reply.send(OutgoingMessage.of(GroupConversationMessages.BAN_NHAC_TEN_NGUOI_NHAN));
                return Decision.of(true);
            }
            String text = GroupConversationPatterns.NHE_NHA_GIUP_MINH.matcher(turn.plain).replaceAll("").stripTrailing();
            var self = GroupConversationPatterns.MINH_TOI_TUI_EM.matcher(text);
            int from = assign.end();
            if (turn.named.isEmpty() && self.find(from)) from = self.end();
            groupTasks.assign(text, from, turn.msg, turn.actor, turn.ws, turn.reply);
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** Hỏi bot làm được gì, xin link xem việc. */
    private Decision<Boolean> helpOrLink(GroupTalk turn) {
        turn.open = team.progress(turn.ws.getId()).open();
        turn.who = turn.named.isEmpty() ? null : person(turn.msg, turn.named.getFirst());
        if (GroupConversationPatterns.LAM_DUOC_GI_GIUP.matcher(turn.f).matches()) {
            turn.reply.send(OutgoingMessage.of(TeamReplyBuilder.groupHelp(facts.botName())));
            return Decision.of(true);
        }
        if (GroupConversationPatterns.LINK_WEB_TRINH_DUYET.matcher(turn.f).matches()) {
            turn.reply.send(OutgoingMessage.of(GroupConversationMessages.XEM_TIEN_DO_NHOM_TREN.formatted(
                    team.shareUrl(team.createShareLink(turn.ws.getId(), turn.actor.user().getId())))));
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** "@Nam làm tới đâu rồi", "slide xong chưa". */
    private Decision<Boolean> askProgress(GroupTalk turn) {
        // Hỏi: "@Nam làm tới đâu rồi", "slide xong chưa"
        var status = GroupConversationPatterns.DA_LAM_XONG_CHUA.matcher(turn.f);
        if (status.matches() && !GroupConversationPatterns.TIEN_DO_NHOM_MOI.matcher(status.group(1)).matches()
                || status.matches() && turn.who != null) {
            var hits = matching(turn.open, status.group(1), turn.who);
            if (hits.isEmpty()) turn.reply.send(OutgoingMessage.of(GroupConversationMessages.KHONG_THAY_VIEC_NAY_TRONG));
            else turn.reply.send(OutgoingMessage.of(lines(hits, turn.ws)));
            return Decision.of(true);
        }
        if (status.matches() || GroupConversationPatterns.TIEN_DO_AI_DANG.matcher(turn.f).matches()) {
            turn.reply.send(TeamReplyBuilder.progress(team.progress(turn.ws.getId()), team::nameOf, turn.ws.zone(), facts.today(turn.ws)));
            return Decision.of(true);
        }
        var by = GroupConversationPatterns.AI_DANG_LAM_PHU.matcher(turn.f);
        if (by.matches()) {
            var hits = matching(turn.open, by.group(1), null);
            turn.reply.send(OutgoingMessage.of(hits.isEmpty() ? GroupConversationMessages.KHONG_THAY_VIEC_NAY_TRONG : lines(hits, turn.ws)));
            return Decision.of(true);
        }
        if (GroupConversationPatterns.CHUA_KHONG_DUNG_KHOAN.matcher(turn.f).matches() || turn.msg.text().strip().endsWith("?")) {
            turn.reply.send(unclear());
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** "dời hạn sang mai 15h", "lùi việc 12 tới thứ 6". */
    private Decision<Boolean> changeDeadline(GroupTalk turn) {
        // Dời hạn: "dời hạn sang mai 15h", "lùi việc 12 tới thứ 6", "dời slide sang thứ 6 9h"
        var move = GroupConversationPatterns.DOI_LUI_CHUYEN_GIA.matcher(turn.f);
        if (move.matches()) {
            var hits = move.group(1) != null ? turn.open.stream().filter(t -> t.getId() == Long.parseLong(move.group(1))).toList()
                    : GroupConversationPatterns.VIEC_NO_CAI_DO.matcher(move.group(2)).matches() ? null : matching(turn.open, move.group(2), turn.who);
            var recent = focus.get(turn.actor.account().getId(), turn.ws.getId(), AssignedTask.class);
            if (hits == null && recent == null) turn.reply.send(OutgoingMessage.of(GroupConversationMessages.BAN_MUON_DOI_VIEC_NAO));
            else if (hits != null && hits.size() != 1) turn.reply.send(pick(hits,
                    GroupConversationMessages.DOI_VIEC_SANG.formatted(turn.s.substring(move.start(3))), turn.ws));
            else groupTasks.moveDeadline(turn.actor, turn.ws, turn.reply, hits == null ? recent
                    : new AssignedTask(hits.getFirst().getId(), hits.getFirst().getDeadline()), turn.s.substring(move.start(3)));
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** "xong việc 12", "slide xong rồi"; hủy thì chỉ gợi ý lệnh. */
    private Decision<Boolean> finishTask(GroupTalk turn) {
        // Xong việc: "xong việc 12", "mình làm xong slide rồi", "slide xong rồi"
        var done = GroupConversationPatterns.MINH_TOI_TUI_EM_2.matcher(turn.f);
        if (done.matches()) {
            String id = done.group(1) != null ? done.group(1) : done.group(3);
            String label = done.group(2) != null ? done.group(2) : done.group(4);
            var hits = id != null ? null : matching(turn.open, GroupConversationPatterns.MINH_TOI_TUI_EM_3.matcher(label).replaceFirst(""), turn.who);
            if (hits != null && hits.size() != 1) turn.reply.send(pick(hits, GroupConversationMessages.XONG_VIEC, turn.ws));
            else groupTasks.change(id != null ? id : String.valueOf(hits.getFirst().getId()), turn.actor.user(), turn.ws, turn.reply, true);
            return Decision.of(true);
        }
        // Hủy theo tên chỉ gợi ý đúng lệnh, vì hủy rồi thì không mở lại được
        var cancel = GroupConversationPatterns.HUY_BO_XOA_DI.matcher(turn.f);
        if (cancel.matches()) {
            if (cancel.group(1) != null) groupTasks.change(cancel.group(1), turn.actor.user(), turn.ws, turn.reply, false);
            else turn.reply.send(pick(matching(turn.open, cancel.group(2), turn.who), GroupConversationMessages.HUY_VIEC, turn.ws));
            return Decision.of(true);
        }
        turn.reply.send(unclear());
        return Decision.next();
    }

    private OutgoingMessage unclear() {
        String me = facts.botName() == null || facts.botName().isBlank() ? GroupConversationMessages.BOT_OI : "@" + facts.botName();
        return OutgoingMessage.of(GroupConversationMessages.MINH_CHUA_HIEU_NEN_DOI.formatted(me, me, me, me));
    }

    private Long person(IncomingMessage msg, Mention m) {
        if (m.externalUserId() != null) return users.resolveMentioned(msg.channel(), m.externalUserId(), m.displayName()).user().getId();
        return m.username() == null ? null : users.findByUsername(msg.channel(), m.username()).map(ChannelAccount::getUserId).orElse(-1L);
    }

    /** Việc đang chờ có tên chứa cụm này, và của đúng người nếu có nêu @tên. */
    private static List<Task> matching(List<Task> open, String label, Long who) {
        String key = label == null ? "" : GroupConversationPatterns.CAI_VIEC_TASK_PHAN.matcher(label).replaceFirst("").strip();
        return open.stream().filter(t -> who == null || who.equals(t.getAssigneeId()))
                .filter(t -> key.isEmpty() || (" " + ChatLanguage.fold(t.getTitle()) + " ").contains(" " + key + " ")).toList();
    }

    private String lines(List<Task> tasks, Workspace ws) {
        return String.join("\n", tasks.stream().limit(ConversationLimits.GROUP_TASKS_SHOWN)
                .map(t -> (t.isOverdue(time.now()) ? GroupConversationMessages.OPEN_TASK_MARK : "⏳ #") + t.getId() + " " + t.getTitle() + " — "
                + team.nameOf(t.getAssigneeId())
                + (t.getDeadline() == null ? ""
                        : GroupConversationMessages.HAN.formatted(VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), ws.zone()),
                        facts.today(ws))))).toList());
    }

    private OutgoingMessage pick(List<Task> hits, String example, Workspace ws) {
        if (hits.isEmpty()) return OutgoingMessage.of(GroupConversationMessages.KHONG_THAY_VIEC_NAY_TRONG_2);
        String me = facts.botName() == null || facts.botName().isBlank() ? GroupConversationMessages.BOT_OI : "@" + facts.botName();
        return OutgoingMessage.of(GroupConversationMessages.DE_CHAC_CHAN_DUNG_VIEC.formatted(lines(hits, ws), me, example.formatted(hits.getFirst().getId())));
    }
}
