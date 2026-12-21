package vn.botnhacviec.web;

import org.springframework.stereotype.Service;
import vn.botnhacviec.assistant.AssistantService;
import vn.botnhacviec.assistant.NoteService;
import vn.botnhacviec.assistant.NoteService.NoteView;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.VnFormat;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.conversation.ConversationService;
import vn.botnhacviec.parser.ParseResult;
import vn.botnhacviec.parser.Recurrence;
import vn.botnhacviec.parser.VietnameseTimeParser;
import vn.botnhacviec.reminder.Reminder;
import vn.botnhacviec.reminder.ReminderService;
import vn.botnhacviec.reminder.ReminderService.Action;
import vn.botnhacviec.reminder.ReminderService.ActionOutcome;
import vn.botnhacviec.reminder.ReminderService.CreateOutcome;
import vn.botnhacviec.team.Task;
import vn.botnhacviec.team.TeamNotifier;
import vn.botnhacviec.team.TeamReplies;
import vn.botnhacviec.team.TeamService;
import vn.botnhacviec.team.TeamService.ChangeOutcome;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.user.ChannelAccount;
import vn.botnhacviec.user.UserService;
import vn.botnhacviec.user.UserService.UserContext;
import vn.botnhacviec.user.Workspace;
import vn.botnhacviec.user.WorkspaceMember;
import vn.botnhacviec.user.WorkspaceMemberRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Ghép dữ liệu cho web dashboard. Mọi thao tác đều kiểm tra quyền theo người dùng đang đăng nhập. */
@Service
public class DashboardService {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final UserService users;
    private final ReminderService reminders;
    private final NoteService notes;
    private final AssistantService assistant;
    private final vn.botnhacviec.spending.SpendingService spending;
    private final TeamService team;
    private final TeamNotifier notifier;
    private final WorkspaceMemberRepository members;
    private final ChannelRegistry channels;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final AppProperties props;

    public DashboardService(UserService users, ReminderService reminders, NoteService notes, AssistantService assistant,
                            TeamService team, TeamNotifier notifier, WorkspaceMemberRepository members,
                            ChannelRegistry channels, VietnameseTimeParser parser, TimeProvider time,
                            AppProperties props,vn.botnhacviec.spending.SpendingService spending) {
        this.spending=spending;
        this.users = users;
        this.reminders = reminders;
        this.notes = notes;
        this.assistant = assistant;
        this.team = team;
        this.notifier = notifier;
        this.members = members;
        this.channels = channels;
        this.parser = parser;
        this.time = time;
        this.props = props;
    }

    // ================================================================== DTO

    public record Me(long id, String name, String timezone, boolean aiEnabled, String botUsername) {
    }

    public record ReminderView(long id, String content, String at, String when, boolean recurring,
                               String recurrence, String remindBefore, String status) {
    }

    public record CalendarEvent(String type, long id, String title, String start, String status, String group) {
    }

    public record NoteDto(long id, String kind, String content, String aiText, String createdAt, boolean photo) {
    }

    public record TaskView(long id, String title, Long assigneeId, String assignee, String deadline,
                           String deadlineAt, String status, String group, Long groupId) {
    }

    public record GroupSummary(long id, String name, String role, int open, long overdue, int done7) {
    }

    public record Member(long userId, String name, String role) {
    }

    public record GroupDetail(long id, String name, String role, List<Member> members, List<TaskView> tasks) {
    }

    public record Overview(Me me, List<ReminderView> today, List<ReminderView> upcoming, List<TaskView> myTasks,
                           List<NoteDto> recentNotes, long pendingCount, long noteCount, int groupCount) {
    }

    public record Account(String channel, String username, boolean dmOpen, boolean primary) {
    }

    public record Settings(String name, String timezone, String digestTime, String quietFrom, String quietTo,
                           String plan, boolean aiEnabled, String aiModel, List<Account> accounts) {
    }

    public record AskResult(List<String> texts, List<Long> photos) {
    }

    public record Photo(byte[] data, String type) {
    }

    // ================================================================== chung

    AppUser user(long uid) {
        return users.find(uid).orElseThrow(() -> new ApiException(401, "Tài khoản không còn tồn tại"));
    }

    public Me me(long uid) {
        AppUser u = user(uid);
        return new Me(u.getId(), u.getDisplayName() == null ? "Bạn" : u.getDisplayName(), u.getTimezone(),
                assistant.aiEnabled(), props.telegram().username());
    }

    public Overview overview(long uid) {
        AppUser u = user(uid);
        ZoneId zone = u.zone();
        LocalDate today = time.nowIn(zone).toLocalDate();
        List<Reminder> up = reminders.upcoming(uid);
        List<ReminderView> todayList = up.stream()
                .filter(r -> LocalDateTime.ofInstant(r.getEventAt(), zone).toLocalDate().equals(today))
                .map(r -> view(r, zone, today)).toList();
        List<NoteView> all = notes.all(uid);
        return new Overview(me(uid), todayList, up.stream().limit(8).map(r -> view(r, zone, today)).toList(),
                myTasks(uid), all.stream().limit(6).map(n -> note(n, zone)).toList(), up.size(), all.size(),
                groups(uid).size());
    }

    // ================================================================== nhắc việc

    public List<ReminderView> reminders(long uid) {
        AppUser u = user(uid);
        LocalDate today = time.nowIn(u.zone()).toLocalDate();
        return reminders.upcoming(uid).stream().map(r -> view(r, u.zone(), today)).toList();
    }

    public ReminderView createReminder(long uid, String text) {
        UserContext ctx = users.contextOf(uid);
        ParseResult p = parse(ctx.user(), text);
        CreateOutcome out = reminders.create(ctx, p, text.strip());
        return switch (out) {
            case CreateOutcome.LimitReached l -> throw ApiException.badRequest(l.reason());
            case CreateOutcome.Created c -> view(c.reminder(), ctx.user().zone(), today(ctx.user()));
        };
    }

    public ReminderView editReminder(long uid, long id, String text) {
        AppUser u = user(uid);
        ParseResult p = parse(u, text);
        return reminders.editById(u, id, p).map(r -> view(r, u.zone(), today(u)))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy nhắc này"));
    }

    public void act(long uid, long id, Action action) {
        if (reminders.act(user(uid), id, action) instanceof ActionOutcome.NotFound) {
            throw ApiException.notFound("Không tìm thấy nhắc này");
        }
    }

    /** Lịch: nhắc (kể cả các lần của nhắc lặp) + hạn việc nhóm, trong khoảng ngày [from, to]. */
    public List<CalendarEvent> calendar(long uid, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || Duration.between(from.atStartOfDay(), to.atStartOfDay()).toDays() > 62) {
            throw ApiException.badRequest("Khoảng ngày không hợp lệ (tối đa 62 ngày)");
        }
        AppUser u = user(uid);
        ZoneId zone = u.zone();
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        List<CalendarEvent> out = new ArrayList<>();
        for (Reminder r : reminders.inRange(uid, start.atZone(zone).toInstant(), end.atZone(zone).toInstant())) {
            Recurrence rule = r.recurrenceRule();
            if (rule == null) {
                out.add(new CalendarEvent("reminder", r.getId(), r.getContent(),
                        LocalDateTime.ofInstant(r.getEventAt(), zone).toString(), r.getStatus().name(), null));
                continue;
            }
            LocalDateTime next = LocalDateTime.ofInstant(r.getEventAt(), zone);
            if (next.isBefore(start)) {
                next = rule.nextAfter(start.minusMinutes(1));
            }
            while (next.isBefore(end)) {
                out.add(new CalendarEvent("reminder", r.getId(), "🔁 " + r.getContent(), next.toString(),
                        "PENDING", null));
                next = rule.afterOccurrence(next);
            }
        }
        for (TaskView t : myTasks(uid)) {
            if (t.deadlineAt() != null) {
                LocalDateTime d = LocalDateTime.parse(t.deadlineAt());
                if (!d.isBefore(start) && d.isBefore(end)) {
                    out.add(new CalendarEvent("task", t.id(), "📌 " + t.title(), t.deadlineAt(), t.status(), t.group()));
                }
            }
        }
        out.sort(Comparator.comparing(CalendarEvent::start));
        return out;
    }

    // ================================================================== ghi chú

    public List<NoteDto> notes(long uid, String q) {
        AppUser u = user(uid);
        List<NoteView> list = q == null || q.isBlank() ? notes.all(uid) : notes.lookup(uid,u.zone(),q,50);
        return list.stream().map(n -> note(n, u.zone())).toList();
    }

    public NoteDto addNote(long uid, String text) {
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest("Nội dung ghi chú đang trống");
        }
        return note(notes.saveText(uid, text.strip()), user(uid).zone());
    }

    public void deleteNote(long uid, long id) {
        if (!notes.delete(uid, id)) {
            throw ApiException.notFound("Không tìm thấy ghi chú này");
        }
    }

    /** Ảnh của ghi chú: lấy từ bản sao lưu, không có thì tải lại từ nền tảng chat. */
    public Photo photo(long uid, long id) {
        NoteView n = notes.find(uid, id).filter(NoteView::isPhoto)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy ảnh"));
        Optional<byte[]> data = notes.readBackup(n);
        if (data.isEmpty() && n.mediaChannel() != null && n.mediaRef() != null) {
            data = channels.get(Channel.valueOf(n.mediaChannel())).flatMap(a -> a.downloadPhoto(n.mediaRef()));
        }
        return data.map(d -> new Photo(d, n.mediaType() == null ? "image/jpeg" : n.mediaType()))
                .orElseThrow(() -> ApiException.notFound("Ảnh không còn tải được"));
    }

    public AskResult ask(long uid, String question,String session) {
        if (question == null || question.isBlank()) {
            throw ApiException.badRequest("Bạn muốn hỏi gì?");
        }
        List<String> texts = new ArrayList<>();
        List<Long> photos = new ArrayList<>();
        if(!vn.botnhacviec.parser.NoteLanguage.recall(question) && !vn.botnhacviec.parser.NoteLanguage.fieldQuestion(question)) {
            var finance=spending.webAsk(user(uid),session,question.strip());
            if(finance.isPresent()) return new AskResult(List.of(finance.get()),List.of());
        }
        boolean answered = assistant.answer(user(uid), question.strip(), new AssistantService.Out() {
            @Override
            public String scope() { return "web-"+session; }
            @Override
            public void send(OutgoingMessage m) {
                texts.add(m.text());
            }

            @Override
            public void sendPhoto(NoteView note, String caption) {
                photos.add(note.id());
            }
        });
        if (!answered) {
            texts.add(assistant.aiEnabled() ? "Mình không trả lời được câu này."
                    : "Mình không thấy ghi chú nào khớp. (Bật AI để hỏi bằng câu tự nhiên.)");
        }
        return new AskResult(texts, photos);
    }

    // ================================================================== nhóm

    public List<GroupSummary> groups(long uid) {
        List<GroupSummary> out = new ArrayList<>();
        for (WorkspaceMember m : members.findByUserId(uid)) {
            Optional<Workspace> ws = team.workspace(m.getWorkspaceId()).filter(w -> w.getType() == Workspace.Type.GROUP);
            ws.ifPresent(w -> {
                TeamService.Progress p = team.progress(w.getId());
                out.add(new GroupSummary(w.getId(), w.getName(), m.getRole().name(), p.open().size(), p.overdue(),
                        p.recentlyDone().size()));
            });
        }
        return out;
    }

    public GroupDetail group(long uid, long groupId) {
        WorkspaceMember me = membership(uid, groupId);
        AppUser u = user(uid);
        TeamService.Progress p = team.progress(groupId);
        LocalDate today = today(u);
        List<TaskView> tasks = new ArrayList<>();
        p.open().forEach(t -> tasks.add(task(t, p.workspace(), u.zone(), today, p.now())));
        p.recentlyDone().forEach(t -> tasks.add(task(t, p.workspace(), u.zone(), today, p.now())));
        List<Member> ms = members.findByWorkspaceId(groupId).stream()
                .map(m -> new Member(m.getUserId(), team.nameOf(m.getUserId()), m.getRole().name())).toList();
        return new GroupDetail(groupId, p.workspace().getName(), me.getRole().name(), ms, tasks);
    }

    /** Giao việc từ web: "làm slide thứ 5 20h" + người được giao (mặc định: chính mình). Báo vào nhóm chat. */
    public TaskView assign(long uid, long groupId, String text, Long assigneeId) {
        membership(uid, groupId);
        AppUser actor = user(uid);
        Long target = assigneeId == null ? uid : assigneeId;
        membership(target, groupId);
        AppUser assignee = user(target);
        Workspace ws = team.workspace(groupId).orElseThrow();
        ZoneId zone = ws.zone();
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest("Bạn chưa ghi nội dung việc");
        }
        ParseResult p = parser.parse(text.strip(), time.nowIn(zone));
        if (p.error() == ParseResult.Error.PAST) {
            throw ApiException.badRequest("Thời hạn này đã qua");
        }
        String title = p.ok() ? p.content() : text.strip();
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest("Bạn chưa ghi nội dung việc");
        }
        title = Character.toUpperCase(title.charAt(0)) + title.substring(1);
        Instant deadline = p.ok() ? p.eventAt().atZone(zone).toInstant() : null;
        TeamService.Assigned a = team.assign(ws, actor, assignee, title, deadline);
        boolean canDm = users.accountsOf(target).stream().anyMatch(ChannelAccount::isDmOpen);
        notifier.sendToGroup(groupId, TeamReplies.assigned(a.task(), team.nameOf(target), canDm, a.reminders(),
                props.telegram().username(), zone, today(actor)));
        return task(a.task(), ws, actor.zone(), today(actor), time.now());
    }

    public void changeTask(long uid, long taskId, boolean done) {
        AppUser u = user(uid);
        ChangeOutcome out = done ? team.complete(taskId, u, null) : team.cancel(taskId, u, null);
        switch (out) {
            case ChangeOutcome.Ok ok -> notifier.sendToGroup(ok.task().getWorkspaceId(), done
                    ? TeamReplies.done(ok.task(), team.nameOf(uid))
                    : OutgoingMessage.of("🗑️ " + team.nameOf(uid) + " đã hủy #" + taskId + ": " + ok.task().getTitle()));
            case ChangeOutcome.NotFound n -> throw ApiException.notFound("Không tìm thấy việc này");
            case ChangeOutcome.Forbidden f -> throw ApiException.forbidden(done
                    ? "Chỉ người được giao, người giao việc hoặc trưởng nhóm mới đánh dấu xong được"
                    : "Chỉ người giao việc hoặc trưởng nhóm mới hủy được");
            case ChangeOutcome.AlreadyClosed c -> throw ApiException.badRequest("Việc này đã đóng rồi");
        }
    }

    public List<TaskView> myTasks(long uid) {
        AppUser u = user(uid);
        LocalDate today = today(u);
        Instant now = time.now();
        return team.openTasksOf(uid).stream().map(m -> {
            Task t = m.task();
            return new TaskView(t.getId(), t.getTitle(), t.getAssigneeId(), team.nameOf(t.getAssigneeId()),
                    t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), u.zone()), today),
                    t.getDeadline() == null ? null : LocalDateTime.ofInstant(t.getDeadline(), u.zone()).toString(),
                    t.isOverdue(now) ? "overdue" : "open", m.workspaceName(), t.getWorkspaceId());
        }).toList();
    }

    // ================================================================== cài đặt

    public Settings settings(long uid) {
        AppUser u = user(uid);
        UserContext ctx = users.contextOf(uid);
        List<Account> accs = users.accountsOf(uid).stream()
                .map(a -> new Account(a.getChannel().name(), a.getUsername(), a.isDmOpen(), a.isPrimary())).toList();
        return new Settings(u.getDisplayName(), u.getTimezone(), t(u.getDigestTime()), t(u.getQuietFrom()),
                t(u.getQuietTo()), ctx.personal().effectivePlan(time.now()).name(), assistant.aiEnabled(),
                assistant.aiEnabled() ? props.ai().model() : null, accs);
    }

    public Settings updateSettings(long uid, String digest, String quietFrom, String quietTo) {
        users.updateDigest(uid, time(digest));
        LocalTime qf = time(quietFrom);
        LocalTime qt = time(quietTo);
        if ((qf == null) != (qt == null) || qf != null && qf.equals(qt)) {
            throw ApiException.badRequest("Giờ yên lặng cần đủ giờ bắt đầu và kết thúc (khác nhau)");
        }
        users.updateQuiet(uid, qf, qt);
        return settings(uid);
    }

    // ================================================================== tiện ích

    private WorkspaceMember membership(long uid, long groupId) {
        return members.findByWorkspaceIdAndUserId(groupId, uid)
                .orElseThrow(() -> ApiException.forbidden("Bạn không ở trong nhóm này"));
    }

    private ParseResult parse(AppUser u, String text) {
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest("Bạn chưa nhập nội dung");
        }
        ParseResult p = parser.parse(text.strip(), time.nowIn(u.zone()));
        if (p.error() == ParseResult.Error.PAST) {
            throw ApiException.badRequest("Thời điểm này đã qua rồi");
        }
        if (!p.ok()) {
            throw ApiException.badRequest("Mình chưa thấy thời gian. Thử: \"mai 8h nộp bài\"");
        }
        return p;
    }

    private LocalDate today(AppUser u) {
        return time.nowIn(u.zone()).toLocalDate();
    }

    private ReminderView view(Reminder r, ZoneId zone, LocalDate today) {
        Recurrence rule = r.recurrenceRule();
        return new ReminderView(r.getId(), r.getContent(), LocalDateTime.ofInstant(r.getEventAt(), zone).toString(),
                VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), zone), today), rule != null,
                rule == null ? null : rule.describe(),
                r.getRemindBeforeMinutes() == null ? null : VnFormat.duration(r.getRemindBeforeMinutes()),
                r.getStatus().name());
    }

    private TaskView task(Task t, Workspace ws, ZoneId zone, LocalDate today, Instant now) {
        String status = t.getStatus() == Task.Status.DONE ? "done" : t.isOverdue(now) ? "overdue" : "open";
        return new TaskView(t.getId(), t.getTitle(), t.getAssigneeId(), team.nameOf(t.getAssigneeId()),
                t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), zone), today),
                t.getDeadline() == null ? null : LocalDateTime.ofInstant(t.getDeadline(), zone).toString(),
                status, ws.getName(), ws.getId());
    }

    private static NoteDto note(NoteView n, ZoneId zone) {
        return new NoteDto(n.id(), n.kind().name(), n.content(), n.aiText(),
                LocalDateTime.ofInstant(n.createdAt(), zone).format(DMY), n.isPhoto());
    }

    private static String t(LocalTime t) {
        return t == null ? null : VnFormat.time(t);
    }

    private static LocalTime time(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        // Dùng lại bộ đọc giờ "7h", "07:30" của phần chat
        return ConversationService.parseClock(s)
                .orElseThrow(() -> ApiException.badRequest("Giờ không hợp lệ: " + s));
    }
}
