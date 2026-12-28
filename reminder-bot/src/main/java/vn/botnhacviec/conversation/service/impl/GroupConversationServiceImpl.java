package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.GroupConversationMessages;
import vn.botnhacviec.conversation.constants.GroupConversationPatterns;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.service.GroupFeatureReplyService;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.planner.service.PlannerTalkService;
import vn.botnhacviec.team.domain.ShareLink;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class GroupConversationServiceImpl implements GroupConversationService {
    private static final Logger log = LoggerFactory.getLogger(GroupConversationServiceImpl.class);
    @Autowired
    @Lazy
    private PlannerTalkService planner;

    private final UserService users;
    private final TeamService team;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final TelegramProperties telegram;
    private final ConversationFocusService focus;
    private final GroupFeatureReplyService features;
    private record AssignedTask(long id,Instant deadline) {}

    public GroupConversationServiceImpl(UserService users, TeamService team, VietnameseTimeParser parser, TimeProvider time,
                             TelegramProperties telegram,ConversationFocusService focus,GroupFeatureReplyService features) {
        this.features = features;
        this.focus=focus;
        this.users = users;
        this.team = team;
        this.parser = parser;
        this.time = time;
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
        Reply reply = new Reply(turn.adapter, turn.msg.externalChatId());

        if (turn.msg.event() == IncomingMessage.Event.BOT_ADDED) {
            reply.send(OutgoingMessage.of(GroupConversationMessages.CHAO_CA_NHOM.formatted(ws.getName(), TeamReplyBuilder.groupHelp(botName()))));
            return Decision.of(true);
        }
        if (turn.spoken != null) {
            speak(turn.msg, turn.spoken, actor, ws, reply);
            return Decision.of(true);
        }
        switch (turn.cmd) {
            case ConversationWords.PLAN -> planner.said(actor, ws, turn.msg.externalChatId(), turn.arg, turn.adapter.supportsButtons()).ifPresent(reply::send);
            case ConversationWords.START, ConversationWords.HELP, ConversationWords.HUONGDAN -> reply.send(OutgoingMessage.of(TeamReplyBuilder.groupHelp(botName())));
            case "doi_han" -> {
                moveDeadline(actor,ws,reply,focus.get(actor.account().getId(),ws.getId(),AssignedTask.class),turn.arg);
            }
            case ConversationWords.GIAO -> assign(turn.msg.text(), turn.msg.text().indexOf(' ') < 0 ? turn.msg.text().length() : turn.msg.text().indexOf(' '), turn.msg, actor, ws, reply);
            case ConversationWords.TIENDO, ConversationWords.PROGRESS -> reply.send(TeamReplyBuilder.progress(team.progress(ws.getId()), team::nameOf,
                    ws.zone(), today(ws)));
            case ConversationWords.XONG, ConversationWords.DONE -> change(turn.arg, actor.user(), ws, reply, true);
            case ConversationWords.HUYVIEC -> change(turn.arg, actor.user(), ws, reply, false);
            case ConversationWords.WEB -> {
                ShareLink link = team.createShareLink(ws.getId(), actor.user().getId());
                reply.send(OutgoingMessage.of(GroupConversationMessages.XEM_TIEN_DO_NHOM_TREN.formatted(team.shareUrl(link))));
            }
            default -> reply.send(OutgoingMessage.of(GroupConversationMessages.LENH_DUNG_KHI_NHAN_RIENG.formatted(turn.cmd)));
        }
        return Decision.next();
    }

    private void moveDeadline(UserContext actor,Workspace ws,Reply reply,AssignedTask task,String when) {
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

    private boolean isBot(Mention m) {
        String me = telegram.username();
        return me != null && !me.isBlank() && me.equalsIgnoreCase(m.username());
    }

    /** Câu gọi đích danh bot, phần gọi tên thay bằng khoảng trắng để vị trí @tên không đổi. Null nếu không gọi bot. */
    private String addressed(IncomingMessage msg) {
        String text = msg.text();
        if (text == null || text.isBlank() || text.length() > ConversationLimits.MAX_GROUP_TEXT) return null;
        boolean called = false;
        var plain = new StringBuilder(text);
        for (Mention m : msg.mentions()) {
            if (!isBot(m) || m.offset() < 0 || m.offset() + m.length() > text.length()) continue;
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

    private void speak(IncomingMessage msg, String plain, UserContext actor, Workspace ws, Reply reply) {
        Decision.firstOf(new GroupTalk(msg, plain, actor, ws, reply), true,
                this::assign, this::helpOrLink, this::askProgress, this::moveDeadline, this::finishTask);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class GroupTalk {
        private final IncomingMessage msg;
        private final String plain;
        private final UserContext actor;
        private final Workspace ws;
        private final Reply reply;
        private List<Mention> named;
        private String s;
        private String f;
        private List<Task> open;
        private Long who;

        private GroupTalk(IncomingMessage msg, String plain, UserContext actor, Workspace ws, Reply reply) {
            this.msg = msg;
            this.plain = plain;
            this.actor = actor;
            this.ws = ws;
            this.reply = reply;
        }
    }

    /** "@Nam làm slide trước thứ 6". */
    private Decision<Boolean> assign(GroupTalk turn) {
        turn.named = turn.msg.mentions().stream().filter(m -> !isBot(m)).toList();
        var words = new StringBuilder(turn.plain);
        for (Mention m : turn.named) for (int i = m.offset(); i < m.offset() + m.length() && i < words.length(); i++) words.setCharAt(i, ' ');
        // Câu không còn @tên nào, dùng để hiểu ý. Giao việc thì dùng plain vì cần vị trí @tên.
        turn.s = GroupConversationPatterns.NHE_NHA_VAY_THE.matcher(GroupConversationPatterns.SPEAK_PATTERN.matcher(TextNormalizer.nfc(words.toString()).replaceAll("\\s+", " ").strip()).replaceFirst("")).replaceAll("").strip();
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
            assign(text, from, turn.msg, turn.actor, turn.ws, turn.reply);
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** Hỏi bot làm được gì, xin link xem việc. */
    private Decision<Boolean> helpOrLink(GroupTalk turn) {
        turn.open = team.progress(turn.ws.getId()).open();
        turn.who = turn.named.isEmpty() ? null : person(turn.msg, turn.named.getFirst());
        if (GroupConversationPatterns.LAM_DUOC_GI_GIUP.matcher(turn.f).matches()) {
            turn.reply.send(OutgoingMessage.of(TeamReplyBuilder.groupHelp(botName())));
            return Decision.of(true);
        }
        if (GroupConversationPatterns.LINK_WEB_TRINH_DUYET.matcher(turn.f).matches()) {
            turn.reply.send(OutgoingMessage.of(GroupConversationMessages.XEM_TIEN_DO_NHOM_TREN.formatted(team.shareUrl(team.createShareLink(turn.ws.getId(), turn.actor.user().getId())))));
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
            turn.reply.send(TeamReplyBuilder.progress(team.progress(turn.ws.getId()), team::nameOf, turn.ws.zone(), today(turn.ws)));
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
    private Decision<Boolean> moveDeadline(GroupTalk turn) {
        // Dời hạn: "dời hạn sang mai 15h", "lùi việc 12 tới thứ 6", "dời slide sang thứ 6 9h"
        var move = GroupConversationPatterns.DOI_LUI_CHUYEN_GIA.matcher(turn.f);
        if (move.matches()) {
            var hits = move.group(1) != null ? turn.open.stream().filter(t -> t.getId() == Long.parseLong(move.group(1))).toList()
                    : GroupConversationPatterns.VIEC_NO_CAI_DO.matcher(move.group(2)).matches() ? null : matching(turn.open, move.group(2), turn.who);
            var recent = focus.get(turn.actor.account().getId(), turn.ws.getId(), AssignedTask.class);
            if (hits == null && recent == null) turn.reply.send(OutgoingMessage.of(GroupConversationMessages.BAN_MUON_DOI_VIEC_NAO));
            else if (hits != null && hits.size() != 1) turn.reply.send(pick(hits, GroupConversationMessages.DOI_VIEC_SANG.formatted(turn.s.substring(move.start(3))), turn.ws));
            else moveDeadline(turn.actor, turn.ws, turn.reply, hits == null ? recent : new AssignedTask(hits.getFirst().getId(), hits.getFirst().getDeadline()), turn.s.substring(move.start(3)));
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
            else change(id != null ? id : String.valueOf(hits.getFirst().getId()), turn.actor.user(), turn.ws, turn.reply, true);
            return Decision.of(true);
        }
        // Hủy theo tên chỉ gợi ý đúng lệnh, vì hủy rồi thì không mở lại được
        var cancel = GroupConversationPatterns.HUY_BO_XOA_DI.matcher(turn.f);
        if (cancel.matches()) {
            if (cancel.group(1) != null) change(cancel.group(1), turn.actor.user(), turn.ws, turn.reply, false);
            else turn.reply.send(pick(matching(turn.open, cancel.group(2), turn.who), GroupConversationMessages.HUY_VIEC, turn.ws));
            return Decision.of(true);
        }
        turn.reply.send(unclear());
        return Decision.next();
    }

    private OutgoingMessage unclear() {
        String me = botName() == null || botName().isBlank() ? GroupConversationMessages.BOT_OI : "@" + botName();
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
        return String.join("\n", tasks.stream().limit(ConversationLimits.GROUP_TASKS_SHOWN).map(t -> (t.isOverdue(time.now()) ? GroupConversationMessages.LINES_TEXT : "⏳ #") + t.getId() + " " + t.getTitle() + " — " + team.nameOf(t.getAssigneeId())
                + (t.getDeadline() == null ? "" : GroupConversationMessages.HAN.formatted(VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), ws.zone()), today(ws))))).toList());
    }

    private OutgoingMessage pick(List<Task> hits, String example, Workspace ws) {
        if (hits.isEmpty()) return OutgoingMessage.of(GroupConversationMessages.KHONG_THAY_VIEC_NAY_TRONG_2);
        String me = botName() == null || botName().isBlank() ? GroupConversationMessages.BOT_OI : "@" + botName();
        return OutgoingMessage.of(GroupConversationMessages.DE_CHAC_CHAN_DUNG_VIEC.formatted(lines(hits, ws), me, example.formatted(hits.getFirst().getId())));
    }

    /** cmdEnd: vị trí bắt đầu nội dung, phần trước đó là lệnh. */
    private void assign(String text, int cmdEnd, IncomingMessage msg, UserContext actor, Workspace ws, Reply reply) {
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
            if (first == null && !isBot(m)) {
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
                a.reminders(), botName(), zone, today(ws)));
    }

    private void change(String arg, AppUser actor, Workspace ws, Reply reply, boolean done) {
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

    private LocalDate today(Workspace ws) {
        return time.nowIn(ws.zone()).toLocalDate();
    }

    private String botName() {
        return telegram.username();
    }

    private record Reply(ChannelAdapter adapter, String chatId) {
        void send(OutgoingMessage m) {
            try {
                adapter.send(chatId, m);
            } catch (RuntimeException e) {
                log.warn("Gửi vào nhóm {} lỗi: {}", chatId, e.getMessage());
            }
        }
    }
}
