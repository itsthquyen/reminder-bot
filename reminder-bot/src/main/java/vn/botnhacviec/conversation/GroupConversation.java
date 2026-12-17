package vn.botnhacviec.conversation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.parser.ParseResult;
import vn.botnhacviec.parser.VietnameseTimeParser;
import vn.botnhacviec.team.ShareLink;
import vn.botnhacviec.team.TeamReplies;
import vn.botnhacviec.team.TeamService;
import vn.botnhacviec.team.TeamService.ChangeOutcome;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.user.ChannelAccount;
import vn.botnhacviec.user.UserService;
import vn.botnhacviec.user.UserService.UserContext;
import vn.botnhacviec.user.Workspace;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;

/** Xử lý tin nhắn trong nhóm chat (giao việc, tiến độ…). */
@Component
public class GroupConversation {

    private static final Logger log = LoggerFactory.getLogger(GroupConversation.class);

    private final UserService users;
    private final TeamService team;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final AppProperties props;
    private final ConversationFocus focus;
    private record AssignedTask(long id,Instant deadline) {}

    public GroupConversation(UserService users, TeamService team, VietnameseTimeParser parser, TimeProvider time,
                             AppProperties props,ConversationFocus focus) {
        this.focus=focus;
        this.users = users;
        this.team = team;
        this.parser = parser;
        this.time = time;
        this.props = props;
    }

    public void handle(IncomingMessage msg, ChannelAdapter adapter) {
        if (msg.event() == IncomingMessage.Event.BOT_REMOVED) {
            team.deactivate(msg.channel(), msg.externalChatId());
            return;
        }
        boolean command = msg.text() != null && msg.text().startsWith("/");
        if (msg.event() != IncomingMessage.Event.BOT_ADDED && !command) {
            return; // trong nhóm chỉ phản hồi lệnh
        }
        String cmd = "";
        String arg = "";
        if (command) {
            String[] parts = msg.text().strip().split("\\s+", 2);
            cmd = parts[0].substring(1).toLowerCase(Locale.ROOT);
            int at = cmd.indexOf('@');
            if (at >= 0) {
                String target = cmd.substring(at + 1);
                String me = props.telegram().username();
                if (me != null && !me.isBlank() && !target.equalsIgnoreCase(me)) {
                    return; // lệnh gửi cho bot khác trong nhóm
                }
                cmd = cmd.substring(0, at);
            }
            arg = parts.length > 1 ? parts[1].strip() : "";
        }

        UserContext actor = users.resolve(msg);
        Workspace ws = team.ensureGroup(msg.channel(), msg.externalChatId(), msg.chatTitle(), actor.user());
        Reply reply = new Reply(adapter, msg.externalChatId());

        if (msg.event() == IncomingMessage.Event.BOT_ADDED) {
            reply.send(OutgoingMessage.of("👋 Chào cả nhóm " + ws.getName() + "!\n\n" + TeamReplies.groupHelp(botName())));
            return;
        }
        switch (cmd) {
            case "start", "help", "huongdan" -> reply.send(OutgoingMessage.of(TeamReplies.groupHelp(botName())));
            case "doi_han" -> {
                var recent=focus.get(actor.account().getId(),ws.getId(),AssignedTask.class);
                var parsed=parser.parse(arg+" công việc",time.nowIn(ws.zone()));
                if(recent==null || !parsed.ok() || parsed.recurrence()!=null) {
                    reply.send(OutgoingMessage.of("Sau khi giao việc, dùng /doi_han mai 15h trong 15 phút."));
                    return;
                }
                var deadline=parsed.eventAt().atZone(ws.zone()).toInstant();
                var task=team.reschedule(ws,actor.user(),recent.id(),recent.deadline(),deadline);
                if(task.isEmpty()) reply.send(OutgoingMessage.of("Việc đã đổi hoặc bạn không có quyền. Xem /tiendo."));
                else {
                    focus.put(actor.account().getId(),ws.getId(),new AssignedTask(recent.id(),deadline),time.now().getEpochSecond()+900);
                    reply.send(OutgoingMessage.of("Đã dời hạn #"+recent.id()+" · "+task.get().getTitle()+" đến "+
                            parsed.eventAt().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))));
                }
            }
            case "giao" -> assign(msg, actor, ws, reply);
            case "tiendo", "progress" -> reply.send(TeamReplies.progress(team.progress(ws.getId()), team::nameOf,
                    ws.zone(), today(ws)));
            case "xong", "done" -> change(arg, actor.user(), ws, reply, true);
            case "huyviec" -> change(arg, actor.user(), ws, reply, false);
            case "web" -> {
                ShareLink link = team.createShareLink(ws.getId(), actor.user().getId());
                reply.send(OutgoingMessage.of("🔗 Xem tiến độ nhóm trên trình duyệt (hết hạn sau 7 ngày):\n"
                        + team.shareUrl(link)));
            }
            default -> reply.send(OutgoingMessage.of("Lệnh /" + cmd + " dùng khi nhắn riêng với mình. "
                    + "Trong nhóm gõ /help để xem các lệnh nhóm."));
        }
    }

    private void assign(IncomingMessage msg, UserContext actor, Workspace ws, Reply reply) {
        String text = msg.text();
        int cmdEnd = text.indexOf(' ');
        if (cmdEnd < 0) {
            cmdEnd = text.length();
        }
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
            if (first == null) {
                first = m;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append(mask[i] ? ' ' : text.charAt(i));
        }
        String rest = sb.toString().replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) {
            reply.send(OutgoingMessage.of("Gõ: /giao @ten <việc> <hạn>, ví dụ: /giao @Nam làm slide thứ 5 20h"));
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
                reply.send(OutgoingMessage.of("🤔 Mình chưa biết @" + first.username() + ". Nhờ bạn ấy gõ một lệnh "
                        + "bất kỳ trong nhóm (vd /tiendo) hoặc nhắn /start riêng với mình, rồi giao lại nhé."));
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
            reply.send(Replies.past());
            return;
        }
        if (title == null || title.isBlank()) {
            reply.send(OutgoingMessage.of("Bạn chưa ghi nội dung việc. Ví dụ: /giao @Nam làm slide thứ 5 20h"));
            return;
        }
        title = Character.toUpperCase(title.charAt(0)) + title.substring(1);

        TeamService.Assigned a = team.assign(ws, actor.user(), assignee, title, deadline);
        focus.put(actor.account().getId(),ws.getId(),new AssignedTask(a.task().getId(),deadline),time.now().getEpochSecond()+900);
        log.info("Nhóm {}: giao việc #{} cho người dùng {}", ws.getId(), a.task().getId(), assignee.getId());
        reply.send(TeamReplies.assigned(a.task(), team.nameOf(assignee.getId()), assigneeAcc.isDmOpen(),
                a.reminders(), botName(), zone, today(ws)));
    }

    private void change(String arg, AppUser actor, Workspace ws, Reply reply, boolean done) {
        String num = arg.replace("#", "").strip();
        if (!num.matches("\\d{1,9}")) {
            reply.send(OutgoingMessage.of(done ? "Gõ /xong <số việc>, vd /xong 12. Xem số bằng /tiendo"
                    : "Gõ /huyviec <số việc>, vd /huyviec 12"));
            return;
        }
        long id = Long.parseLong(num);
        ChangeOutcome out = done ? team.complete(id, actor, ws.getId()) : team.cancel(id, actor, ws.getId());
        String text = switch (out) {
            case ChangeOutcome.Ok ok -> done ? TeamReplies.done(ok.task(), team.nameOf(actor.getId())).text()
                    : "🗑️ Đã hủy #" + id + ": " + ok.task().getTitle();
            case ChangeOutcome.NotFound n -> "Không có việc #" + id + " trong nhóm này. Xem bằng /tiendo";
            case ChangeOutcome.Forbidden f -> done
                    ? "Chỉ người được giao, người giao việc hoặc trưởng nhóm mới đánh dấu xong được."
                    : "Chỉ người giao việc hoặc trưởng nhóm mới hủy được.";
            case ChangeOutcome.AlreadyClosed c -> "Việc #" + id + " đã đóng rồi.";
        };
        reply.send(OutgoingMessage.of(text));
    }

    private LocalDate today(Workspace ws) {
        return time.nowIn(ws.zone()).toLocalDate();
    }

    private String botName() {
        return props.telegram().username();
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
