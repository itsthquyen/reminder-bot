package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.team.domain.ShareLink;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.ChannelAccount;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.user.service.UserService.UserContext;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class GroupConversationServiceImpl implements GroupConversationService {

    private static final Logger log = LoggerFactory.getLogger(GroupConversationServiceImpl.class);

    private final UserService users;
    private final TeamService team;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final AppProperties props;
    private final ConversationFocusService focus;
    private record AssignedTask(long id,Instant deadline) {}

    public GroupConversationServiceImpl(UserService users, TeamService team, VietnameseTimeParser parser, TimeProvider time,
                             AppProperties props,ConversationFocusService focus) {
        this.focus=focus;
        this.users = users;
        this.team = team;
        this.parser = parser;
        this.time = time;
        this.props = props;
    }

    @Override
    public void handle(IncomingMessage msg, ChannelAdapter adapter) {
        if (msg.event() == IncomingMessage.Event.BOT_REMOVED) {
            team.deactivate(msg.channel(), msg.externalChatId());
            return;
        }
        boolean command = msg.text() != null && msg.text().startsWith("/");
        String spoken = command || msg.event() == IncomingMessage.Event.BOT_ADDED ? null : addressed(msg);
        if (msg.event() != IncomingMessage.Event.BOT_ADDED && !command && spoken == null) {
            return; // trong nhóm chỉ phản hồi lệnh hoặc câu gọi đích danh bot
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
            reply.send(OutgoingMessage.of("👋 Chào cả nhóm " + ws.getName() + "!\n\n" + TeamReplyBuilder.groupHelp(botName())));
            return;
        }
        if (spoken != null) {
            speak(msg, spoken, actor, ws, reply);
            return;
        }
        switch (cmd) {
            case "start", "help", "huongdan" -> reply.send(OutgoingMessage.of(TeamReplyBuilder.groupHelp(botName())));
            case "doi_han" -> {
                moveDeadline(actor,ws,reply,focus.get(actor.account().getId(),ws.getId(),AssignedTask.class),arg);
            }
            case "giao" -> assign(msg.text(), msg.text().indexOf(' ') < 0 ? msg.text().length() : msg.text().indexOf(' '), msg, actor, ws, reply);
            case "tiendo", "progress" -> reply.send(TeamReplyBuilder.progress(team.progress(ws.getId()), team::nameOf,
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

    private void moveDeadline(UserContext actor,Workspace ws,Reply reply,AssignedTask task,String when) {
        var parsed=parser.parse(when+" công việc",time.nowIn(ws.zone()));
        if(task==null || !parsed.ok() || parsed.recurrence()!=null) {
            reply.send(OutgoingMessage.of("Sau khi giao việc, dùng /doi_han mai 15h trong 15 phút."));
            return;
        }
        var deadline=parsed.eventAt().atZone(ws.zone()).toInstant();
        var moved=team.reschedule(ws,actor.user(),task.id(),task.deadline(),deadline);
        if(moved.isEmpty()) reply.send(OutgoingMessage.of("Việc đã đổi hoặc bạn không có quyền. Xem /tiendo."));
        else {
            focus.put(actor.account().getId(),ws.getId(),new AssignedTask(task.id(),deadline),time.now().getEpochSecond()+900);
            reply.send(OutgoingMessage.of("Đã dời hạn #"+task.id()+" · "+moved.get().getTitle()+" đến "+
                    parsed.eventAt().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))));
        }
    }

    // ------------------------------------------------------------------ nói thường trong nhóm

    private static final Pattern CALL = Pattern.compile("(?iuU)^\\s*(?:bot|ad) ?(?:ơi|oi|,|:) ?");

    private boolean isBot(Mention m) {
        String me = props.telegram().username();
        return me != null && !me.isBlank() && me.equalsIgnoreCase(m.username());
    }

    /** Câu gọi đích danh bot, phần gọi tên thay bằng khoảng trắng để vị trí @tên không đổi. Null nếu không gọi bot. */
    private String addressed(IncomingMessage msg) {
        String text = msg.text();
        if (text == null || text.isBlank() || text.length() > 1000) return null;
        boolean called = false;
        var plain = new StringBuilder(text);
        for (Mention m : msg.mentions()) {
            if (!isBot(m) || m.offset() < 0 || m.offset() + m.length() > text.length()) continue;
            for (int i = m.offset(); i < m.offset() + m.length(); i++) plain.setCharAt(i, ' ');
            called = true;
        }
        var call = CALL.matcher(plain);
        if (call.find()) {
            for (int i = 0; i < call.end(); i++) plain.setCharAt(i, ' ');
            called = true;
        }
        return called ? plain.toString() : null;
    }

    private static final Pattern ASSIGN = Pattern.compile("(?iuU)^[\\s,:]*(?:(?:nhờ|hãy|giúp mình) )?(?:giao việc|giao|phân công|phân việc|phân)(?: cho)?(?=\\s)");
    private static final String TASK = "(?:viec |task |cong viec )?";

    private void speak(IncomingMessage msg, String plain, UserContext actor, Workspace ws, Reply reply) {
        var named = msg.mentions().stream().filter(m -> !isBot(m)).toList();
        var words = new StringBuilder(plain);
        for (Mention m : named) for (int i = m.offset(); i < m.offset() + m.length() && i < words.length(); i++) words.setCharAt(i, ' ');
        // Câu không còn @tên nào, dùng để hiểu ý. Giao việc thì dùng plain vì cần vị trí @tên.
        String s = TextNormalizer.nfc(words.toString()).replaceAll("\\s+", " ").strip().replaceFirst("[.!?]+$", "")
                .replaceAll("(?iuU)(?: (?:nhé|nha|nhe|ạ|vậy|thế|nhỉ|với|giúp mình|giùm mình|hộ mình|bot))+$", "").strip();
        String f = ChatLanguage.fold(s);
        var assign = ASSIGN.matcher(plain);
        if (assign.find()) {
            if (named.isEmpty() && !f.matches("^(?:nho |hay |giup minh )?(?:giao viec|giao|phan cong|phan viec|phan)(?: cho)? (?:minh|toi|tui|em)\\b.*")) {
                reply.send(OutgoingMessage.of("Bạn nhắc tên người nhận bằng @ để mình giao đúng người, ví dụ “giao @Nam làm slide thứ 5 20h”. Tự nhận việc thì nhắn “giao cho mình …”. Chưa giao."));
                return;
            }
            String text = plain.replaceAll("(?iuU)(?<=\\s)(?:nhé|nha|nhe|ạ|giúp mình|giùm mình)(?=[\\s.!]*$)", "").stripTrailing();
            var self = Pattern.compile("(?iuU)\\G\\s+(?:mình|tôi|tui|em)(?=\\s)").matcher(text);
            int from = assign.end();
            if (named.isEmpty() && self.find(from)) from = self.end();
            assign(text, from, msg, actor, ws, reply);
            return;
        }
        var open = team.progress(ws.getId()).open();
        Long who = named.isEmpty() ? null : person(msg, named.getFirst());
        if (f.matches(".*\\b(?:lam duoc gi|giup (?:duoc )?gi|huong dan|help|cach dung|dung the nao)\\b.*|")) {
            reply.send(OutgoingMessage.of(TeamReplyBuilder.groupHelp(botName())));
            return;
        }
        if (f.matches(".*\\b(?:link|web|trinh duyet)\\b.*")) {
            reply.send(OutgoingMessage.of("🔗 Xem tiến độ nhóm trên trình duyệt (hết hạn sau 7 ngày):\n" + team.shareUrl(team.createShareLink(ws.getId(), actor.user().getId()))));
            return;
        }
        // Hỏi: "@Nam làm tới đâu rồi", "slide xong chưa"
        var status = Pattern.compile("^" + TASK + "(.*?) ?(?:da )?(?:lam )?(?:xong chua|xong het chua|toi dau|den dau|the nao|sao roi|ra sao)(?: roi)?$").matcher(f);
        if (status.matches() && !status.group(1).matches("(?:.*\\b)?(?:tien do|nhom|moi nguoi|ca nhom|cac viec|cong viec)?")
                || status.matches() && who != null) {
            var hits = matching(open, status.group(1), who);
            if (hits.isEmpty()) reply.send(OutgoingMessage.of("Không thấy việc này trong các việc đang chờ. Xem tất cả bằng /tiendo."));
            else reply.send(OutgoingMessage.of(lines(hits, ws)));
            return;
        }
        if (status.matches() || f.matches(".*\\b(?:tien do|ai (?:dang )?(?:lam|phu trach) (?:gi|viec gi|nhung gi)|danh sach viec|cac viec|viec cua nhom)\\b.*|.*\\b(?:con|co) (?:nhung )?viec (?:gi|nao)\\b.*|.*\\bviec nao\\b.*\\b(?:tre|chua xong|con)\\b.*")) {
            reply.send(TeamReplyBuilder.progress(team.progress(ws.getId()), team::nameOf, ws.zone(), today(ws)));
            return;
        }
        var by = Pattern.compile("^ai (?:dang )?(?:lam|phu trach|nhan) (.+)$").matcher(f);
        if (by.matches()) {
            var hits = matching(open, by.group(1), null);
            reply.send(OutgoingMessage.of(hits.isEmpty() ? "Không thấy việc này trong các việc đang chờ. Xem tất cả bằng /tiendo." : lines(hits, ws)));
            return;
        }
        if (f.matches(".*\\b(?:chua|khong|dung|khoan)\\b.*") || msg.text().strip().endsWith("?")) {
            reply.send(unclear());
            return;
        }
        // Dời hạn: "dời hạn sang mai 15h", "lùi việc 12 tới thứ 6", "dời slide sang thứ 6 9h"
        var move = Pattern.compile("^(?:doi|lui|chuyen|gia han|hoan)(?: han| deadline)?(?: cua| cho)? ?" + TASK + "(?:#?(\\d{1,9})|(.*?)) ?\\b(?:sang|qua|toi|den|thanh|lai|them den) (.+)$").matcher(f);
        if (move.matches()) {
            var hits = move.group(1) != null ? open.stream().filter(t -> t.getId() == Long.parseLong(move.group(1))).toList()
                    : move.group(2).matches("|viec|no|cai do|viec do|viec nay|han|deadline") ? null : matching(open, move.group(2), who);
            var recent = focus.get(actor.account().getId(), ws.getId(), AssignedTask.class);
            if (hits == null && recent == null) reply.send(OutgoingMessage.of("Bạn muốn dời việc nào? Ví dụ “dời việc 12 sang mai 15h”. Chưa đổi gì."));
            else if (hits != null && hits.size() != 1) reply.send(pick(hits, "dời việc %d sang " + s.substring(move.start(3)), ws));
            else moveDeadline(actor, ws, reply, hits == null ? recent : new AssignedTask(hits.getFirst().getId(), hits.getFirst().getDeadline()), s.substring(move.start(3)));
            return;
        }
        // Xong việc: "xong việc 12", "mình làm xong slide rồi", "slide xong rồi"
        var done = Pattern.compile("^(?:(?:minh|toi|tui|em) )?(?:da |vua )?(?:lam |hoan thanh )?(?:xong|hoan thanh) " + TASK + "(?:#?(\\d{1,9})|(.+?))(?: roi)?$|^" + TASK + "(?:#?(\\d{1,9})|(.+?)) (?:da )?(?:lam )?(?:xong|hoan thanh)(?: roi)?$").matcher(f);
        if (done.matches()) {
            String id = done.group(1) != null ? done.group(1) : done.group(3), label = done.group(2) != null ? done.group(2) : done.group(4);
            var hits = id != null ? null : matching(open, label.replaceFirst("^(?:minh|toi|tui|em) ", ""), who);
            if (hits != null && hits.size() != 1) reply.send(pick(hits, "xong việc %d", ws));
            else change(id != null ? id : String.valueOf(hits.getFirst().getId()), actor.user(), ws, reply, true);
            return;
        }
        // Hủy theo tên chỉ gợi ý đúng lệnh, vì hủy rồi thì không mở lại được
        var cancel = Pattern.compile("^(?:huy|bo|xoa) " + TASK + "(?:#?(\\d{1,9})|(.+?))(?: di)?$").matcher(f);
        if (cancel.matches()) {
            if (cancel.group(1) != null) change(cancel.group(1), actor.user(), ws, reply, false);
            else reply.send(pick(matching(open, cancel.group(2), who), "hủy việc %d", ws));
            return;
        }
        reply.send(unclear());
    }

    private OutgoingMessage unclear() {
        String me = botName() == null || botName().isBlank() ? "bot ơi" : "@" + botName();
        return OutgoingMessage.of("Mình chưa hiểu nên chưa đổi gì. Bạn thử:\n• " + me + " giao @Nam làm slide thứ 5 20h\n• " + me + " tiến độ\n• " + me + " xong việc 12\n• " + me + " dời việc 12 sang mai 15h\nXem đủ lệnh bằng /help");
    }

    private Long person(IncomingMessage msg, Mention m) {
        if (m.externalUserId() != null) return users.resolveMentioned(msg.channel(), m.externalUserId(), m.displayName()).user().getId();
        return m.username() == null ? null : users.findByUsername(msg.channel(), m.username()).map(ChannelAccount::getUserId).orElse(-1L);
    }

    /** Việc đang chờ có tên chứa cụm này, và của đúng người nếu có nêu @tên. */
    private static List<Task> matching(List<Task> open, String label, Long who) {
        String key = label == null ? "" : label.replaceFirst("^(?:cai|viec|task|phan) ", "").strip();
        return open.stream().filter(t -> who == null || who.equals(t.getAssigneeId()))
                .filter(t -> key.isEmpty() || (" " + ChatLanguage.fold(t.getTitle()) + " ").contains(" " + key + " ")).toList();
    }

    private String lines(List<Task> tasks, Workspace ws) {
        return String.join("\n", tasks.stream().limit(10).map(t -> (t.isOverdue(time.now()) ? "🔴 #" : "⏳ #") + t.getId() + " " + t.getTitle() + " — " + team.nameOf(t.getAssigneeId())
                + (t.getDeadline() == null ? "" : " — hạn " + VnFormat.when(java.time.LocalDateTime.ofInstant(t.getDeadline(), ws.zone()), today(ws)))).toList());
    }

    private OutgoingMessage pick(List<Task> hits, String example, Workspace ws) {
        if (hits.isEmpty()) return OutgoingMessage.of("Không thấy việc này trong các việc đang chờ. Xem số việc bằng /tiendo. Chưa đổi gì.");
        String me = botName() == null || botName().isBlank() ? "bot ơi" : "@" + botName();
        return OutgoingMessage.of(lines(hits, ws) + "\nĐể chắc chắn đúng việc, nhắn “" + me + " " + example.formatted(hits.getFirst().getId()) + "”. Chưa đổi gì.");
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
            reply.send(ReplyBuilder.past());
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
        reply.send(TeamReplyBuilder.assigned(a.task(), team.nameOf(assignee.getId()), assigneeAcc.isDmOpen(),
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
            case ChangeOutcome.Ok ok -> done ? TeamReplyBuilder.done(ok.task(), team.nameOf(actor.getId())).text()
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
