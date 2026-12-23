package vn.botnhacviec.dashboard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.dashboard.constants.DashboardMessages;
import vn.botnhacviec.dashboard.dto.AskResultDto;
import vn.botnhacviec.dashboard.dto.CalendarEventDto;
import vn.botnhacviec.dashboard.dto.ChannelAccountDto;
import vn.botnhacviec.dashboard.dto.GroupDetailDto;
import vn.botnhacviec.dashboard.dto.GroupMemberDto;
import vn.botnhacviec.dashboard.dto.GroupSummaryDto;
import vn.botnhacviec.dashboard.dto.MeDto;
import vn.botnhacviec.dashboard.dto.NoteDto;
import vn.botnhacviec.dashboard.dto.OverviewDto;
import vn.botnhacviec.dashboard.dto.PhotoDto;
import vn.botnhacviec.dashboard.dto.ReminderDto;
import vn.botnhacviec.dashboard.dto.SettingsDto;
import vn.botnhacviec.dashboard.dto.TaskDto;
import vn.botnhacviec.dashboard.service.DashboardService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.reminder.service.ReminderService.ActionOutcome;
import vn.botnhacviec.reminder.service.ReminderService.CreateOutcome;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.ChannelAccount;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.service.UserService;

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

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern(DateFormats.DAY);

    private final UserService users;
    private final ReminderService reminders;
    private final NoteService notes;
    private final AssistantService assistant;
    private final ExpenseConversationService spending;
    private final ExpenseReportService expenseReportService;
    private final TeamService team;
    private final TeamNotificationService notifier;
    private final WorkspaceMemberRepository members;
    private final ChannelRegistry channels;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final AppProperties props;

    public DashboardServiceImpl(UserService users, ReminderService reminders, NoteService notes, AssistantService assistant,
                            TeamService team, TeamNotificationService notifier, WorkspaceMemberRepository members,
                            ChannelRegistry channels, VietnameseTimeParser parser, TimeProvider time,
                            AppProperties props,ExpenseConversationService spending, ExpenseReportService expenseReportService) {
        this.spending=spending;
        this.expenseReportService = expenseReportService;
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














    @Override
    public AppUser user(long uid) {
        return users.find(uid).orElseThrow(() -> new ApiException(401, DashboardMessages.TAI_KHOAN_KHONG_CON_TON));
    }

    @Override
    public MeDto me(long uid) {
        AppUser u = user(uid);
        return new MeDto(u.getId(), u.getDisplayName() == null ? DashboardMessages.BAN : u.getDisplayName(), u.getTimezone(),
                assistant.aiEnabled(), props.telegram().username());
    }

    @Override
    public OverviewDto overview(long uid) {
        AppUser u = user(uid);
        ZoneId zone = u.zone();
        LocalDate today = time.nowIn(zone).toLocalDate();
        List<Reminder> up = reminders.upcoming(uid);
        List<ReminderDto> todayList = up.stream()
                .filter(r -> LocalDateTime.ofInstant(r.getEventAt(), zone).toLocalDate().equals(today))
                .map(r -> view(r, zone, today)).toList();
        List<NoteView> all = notes.all(uid);
        return new OverviewDto(me(uid), todayList, up.stream().limit(8).map(r -> view(r, zone, today)).toList(),
                myTasks(uid), all.stream().limit(6).map(n -> note(n, zone)).toList(), up.size(), all.size(),
                groups(uid).size());
    }

    @Override
    public List<ReminderDto> reminders(long uid) {
        AppUser u = user(uid);
        LocalDate today = time.nowIn(u.zone()).toLocalDate();
        return reminders.upcoming(uid).stream().map(r -> view(r, u.zone(), today)).toList();
    }

    @Override
    public ReminderDto createReminder(long uid, String text) {
        UserContext ctx = users.contextOf(uid);
        ParseResult p = parse(ctx.user(), text);
        CreateOutcome out = reminders.create(ctx, p, text.strip());
        return switch (out) {
            case CreateOutcome.LimitReached l -> throw ApiException.badRequest(l.reason());
            case CreateOutcome.Created c -> view(c.reminder(), ctx.user().zone(), today(ctx.user()));
        };
    }

    @Override
    public ReminderDto editReminder(long uid, long id, String text) {
        AppUser u = user(uid);
        ParseResult p = parse(u, text);
        return reminders.editById(u, id, p).map(r -> view(r, u.zone(), today(u)))
                .orElseThrow(() -> ApiException.notFound(DashboardMessages.KHONG_TIM_THAY_NHAC_NAY));
    }

    @Override
    public void act(long uid, long id, Action action) {
        if (reminders.act(user(uid), id, action) instanceof ActionOutcome.NotFound) {
            throw ApiException.notFound(DashboardMessages.KHONG_TIM_THAY_NHAC_NAY);
        }
    }

    @Override
    public List<CalendarEventDto> calendar(long uid, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || Duration.between(from.atStartOfDay(), to.atStartOfDay()).toDays() > 62) {
            throw ApiException.badRequest(DashboardMessages.KHOANG_NGAY_KHONG_HOP_LE);
        }
        AppUser u = user(uid);
        ZoneId zone = u.zone();
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        List<CalendarEventDto> out = new ArrayList<>();
        for (Reminder r : reminders.inRange(uid, start.atZone(zone).toInstant(), end.atZone(zone).toInstant())) {
            Recurrence rule = r.recurrenceRule();
            if (rule == null) {
                out.add(new CalendarEventDto("reminder", r.getId(), r.getContent(),
                        LocalDateTime.ofInstant(r.getEventAt(), zone).toString(), r.getStatus().name(), null));
                continue;
            }
            LocalDateTime next = LocalDateTime.ofInstant(r.getEventAt(), zone);
            if (next.isBefore(start)) {
                next = rule.nextAfter(start.minusMinutes(1));
            }
            while (next.isBefore(end)) {
                out.add(new CalendarEventDto("reminder", r.getId(), DashboardMessages.CALENDAR_TEXT.formatted(r.getContent()), next.toString(),
                        "PENDING", null));
                next = rule.afterOccurrence(next);
            }
        }
        for (TaskDto t : myTasks(uid)) {
            if (t.deadlineAt() != null) {
                LocalDateTime d = LocalDateTime.parse(t.deadlineAt());
                if (!d.isBefore(start) && d.isBefore(end)) {
                    out.add(new CalendarEventDto("task", t.id(), DashboardMessages.CALENDAR_TEXT_2.formatted(t.title()), t.deadlineAt(), t.status(), t.group()));
                }
            }
        }
        out.sort(Comparator.comparing(CalendarEventDto::start));
        return out;
    }

    @Override
    public List<NoteDto> notes(long uid, String q) {
        AppUser u = user(uid);
        List<NoteView> list = q == null || q.isBlank() ? notes.all(uid) : notes.lookup(uid,u.zone(),q,50);
        return list.stream().map(n -> note(n, u.zone())).toList();
    }

    @Override
    public NoteDto addNote(long uid, String text) {
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.NOI_DUNG_GHI_CHU_DANG);
        }
        return note(notes.saveText(uid, text.strip()), user(uid).zone());
    }

    @Override
    public void deleteNote(long uid, long id) {
        if (!notes.delete(uid, id)) {
            throw ApiException.notFound(DashboardMessages.KHONG_TIM_THAY_GHI_CHU);
        }
    }

    @Override
    public PhotoDto photo(long uid, long id) {
        NoteView n = notes.find(uid, id).filter(NoteView::isPhoto)
                .orElseThrow(() -> ApiException.notFound(DashboardMessages.KHONG_TIM_THAY_ANH));
        Optional<byte[]> data = notes.readBackup(n);
        if (data.isEmpty() && n.mediaChannel() != null && n.mediaRef() != null) {
            data = channels.get(Channel.valueOf(n.mediaChannel())).flatMap(a -> a.downloadPhoto(n.mediaRef()));
        }
        return data.map(d -> new PhotoDto(d, n.mediaType() == null ? "image/jpeg" : n.mediaType()))
                .orElseThrow(() -> ApiException.notFound(DashboardMessages.ANH_KHONG_CON_TAI_DUOC));
    }

    @Override
    public AskResultDto ask(long uid, String question,String session) {
        if (question == null || question.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_MUON_HOI_GI);
        }
        List<String> texts = new ArrayList<>();
        List<Long> photos = new ArrayList<>();
        if(!NoteLanguage.recall(question) && !NoteLanguage.fieldQuestion(question)) {
            var finance=expenseReportService.webAsk(user(uid),session,question.strip());
            if(finance.isPresent()) return new AskResultDto(List.of(finance.get()),List.of());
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
            texts.add(assistant.aiEnabled() ? DashboardMessages.MINH_KHONG_TRA_LOI_DUOC
                    : DashboardMessages.MINH_KHONG_THAY_GHI_CHU);
        }
        return new AskResultDto(texts, photos);
    }

    @Override
    public List<GroupSummaryDto> groups(long uid) {
        List<GroupSummaryDto> out = new ArrayList<>();
        for (WorkspaceMember m : members.findByUserId(uid)) {
            Optional<Workspace> ws = team.workspace(m.getWorkspaceId()).filter(w -> w.getType() == Workspace.Type.GROUP);
            ws.ifPresent(w -> {
                TeamProgress p = team.progress(w.getId());
                out.add(new GroupSummaryDto(w.getId(), w.getName(), m.getRole().name(), p.open().size(), p.overdue(),
                        p.recentlyDone().size()));
            });
        }
        return out;
    }

    @Override
    public GroupDetailDto group(long uid, long groupId) {
        WorkspaceMember me = membership(uid, groupId);
        AppUser u = user(uid);
        TeamProgress p = team.progress(groupId);
        LocalDate today = today(u);
        List<TaskDto> tasks = new ArrayList<>();
        p.open().forEach(t -> tasks.add(task(t, p.workspace(), u.zone(), today, p.now())));
        p.recentlyDone().forEach(t -> tasks.add(task(t, p.workspace(), u.zone(), today, p.now())));
        List<GroupMemberDto> ms = members.findByWorkspaceId(groupId).stream()
                .map(m -> new GroupMemberDto(m.getUserId(), team.nameOf(m.getUserId()), m.getRole().name())).toList();
        return new GroupDetailDto(groupId, p.workspace().getName(), me.getRole().name(), ms, tasks);
    }

    @Override
    public TaskDto assign(long uid, long groupId, String text, Long assigneeId) {
        membership(uid, groupId);
        AppUser actor = user(uid);
        Long target = assigneeId == null ? uid : assigneeId;
        membership(target, groupId);
        AppUser assignee = user(target);
        Workspace ws = team.workspace(groupId).orElseThrow();
        ZoneId zone = ws.zone();
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_CHUA_GHI_NOI_DUNG);
        }
        ParseResult p = parser.parse(text.strip(), time.nowIn(zone));
        if (p.error() == ParseResult.Error.PAST) {
            throw ApiException.badRequest(DashboardMessages.THOI_HAN_NAY_DA_QUA);
        }
        String title = p.ok() ? p.content() : text.strip();
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_CHUA_GHI_NOI_DUNG);
        }
        title = Character.toUpperCase(title.charAt(0)) + title.substring(1);
        Instant deadline = p.ok() ? p.eventAt().atZone(zone).toInstant() : null;
        TaskAssignment a = team.assign(ws, actor, assignee, title, deadline);
        boolean canDm = users.accountsOf(target).stream().anyMatch(ChannelAccount::isDmOpen);
        notifier.sendToGroup(groupId, TeamReplyBuilder.assigned(a.task(), team.nameOf(target), canDm, a.reminders(),
                props.telegram().username(), zone, today(actor)));
        return task(a.task(), ws, actor.zone(), today(actor), time.now());
    }

    @Override
    public void changeTask(long uid, long taskId, boolean done) {
        AppUser u = user(uid);
        ChangeOutcome out = done ? team.complete(taskId, u, null) : team.cancel(taskId, u, null);
        switch (out) {
            case ChangeOutcome.Ok ok -> notifier.sendToGroup(ok.task().getWorkspaceId(), done
                    ? TeamReplyBuilder.done(ok.task(), team.nameOf(uid))
                    : OutgoingMessage.of(DashboardMessages.DA_HUY.formatted(team.nameOf(uid), taskId, ok.task().getTitle())));
            case ChangeOutcome.NotFound n -> throw ApiException.notFound(DashboardMessages.KHONG_TIM_THAY_VIEC_NAY);
            case ChangeOutcome.Forbidden f -> throw ApiException.forbidden(done
                    ? DashboardMessages.CHI_NGUOI_DUOC_GIAO_VIEC
                    : DashboardMessages.CHI_NGUOI_GIAO_VIEC_HOAC);
            case ChangeOutcome.AlreadyClosed c -> throw ApiException.badRequest(DashboardMessages.VIEC_NAY_DA_DONG_ROI);
        }
    }

    @Override
    public List<TaskDto> myTasks(long uid) {
        AppUser u = user(uid);
        LocalDate today = today(u);
        Instant now = time.now();
        return team.openTasksOf(uid).stream().map(m -> {
            Task t = m.task();
            return new TaskDto(t.getId(), t.getTitle(), t.getAssigneeId(), team.nameOf(t.getAssigneeId()),
                    t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), u.zone()), today),
                    t.getDeadline() == null ? null : LocalDateTime.ofInstant(t.getDeadline(), u.zone()).toString(),
                    t.isOverdue(now) ? "overdue" : "open", m.workspaceName(), t.getWorkspaceId());
        }).toList();
    }

    @Override
    public SettingsDto settings(long uid) {
        AppUser u = user(uid);
        UserContext ctx = users.contextOf(uid);
        List<ChannelAccountDto> accs = users.accountsOf(uid).stream()
                .map(a -> new ChannelAccountDto(a.getChannel().name(), a.getUsername(), a.isDmOpen(), a.isPrimary())).toList();
        return new SettingsDto(u.getDisplayName(), u.getTimezone(), t(u.getDigestTime()), t(u.getQuietFrom()),
                t(u.getQuietTo()), ctx.personal().effectivePlan(time.now()).name(), assistant.aiEnabled(),
                assistant.aiEnabled() ? props.ai().model() : null, accs);
    }

    @Override
    public SettingsDto updateSettings(long uid, String digest, String quietFrom, String quietTo) {
        users.updateDigest(uid, time(digest));
        LocalTime qf = time(quietFrom);
        LocalTime qt = time(quietTo);
        if ((qf == null) != (qt == null) || qf != null && qf.equals(qt)) {
            throw ApiException.badRequest(DashboardMessages.GIO_YEN_LANG_CAN_DU);
        }
        users.updateQuiet(uid, qf, qt);
        return settings(uid);
    }

    // ================================================================== tiện ích

    private WorkspaceMember membership(long uid, long groupId) {
        return members.findByWorkspaceIdAndUserId(groupId, uid)
                .orElseThrow(() -> ApiException.forbidden(DashboardMessages.BAN_KHONG_TRONG_NHOM_NAY));
    }

    private ParseResult parse(AppUser u, String text) {
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_CHUA_NHAP_NOI_DUNG);
        }
        ParseResult p = parser.parse(text.strip(), time.nowIn(u.zone()));
        if (p.error() == ParseResult.Error.PAST) {
            throw ApiException.badRequest(DashboardMessages.THOI_DIEM_NAY_DA_QUA);
        }
        if (!p.ok()) {
            throw ApiException.badRequest(DashboardMessages.MINH_CHUA_THAY_THOI_GIAN);
        }
        return p;
    }

    private LocalDate today(AppUser u) {
        return time.nowIn(u.zone()).toLocalDate();
    }

    private ReminderDto view(Reminder r, ZoneId zone, LocalDate today) {
        Recurrence rule = r.recurrenceRule();
        return new ReminderDto(r.getId(), r.getContent(), LocalDateTime.ofInstant(r.getEventAt(), zone).toString(),
                VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), zone), today), rule != null,
                rule == null ? null : rule.describe(),
                r.getRemindBeforeMinutes() == null ? null : VnFormat.duration(r.getRemindBeforeMinutes()),
                r.getStatus().name());
    }

    private TaskDto task(Task t, Workspace ws, ZoneId zone, LocalDate today, Instant now) {
        String status = t.getStatus() == Task.Status.DONE ? "done" : t.isOverdue(now) ? "overdue" : "open";
        return new TaskDto(t.getId(), t.getTitle(), t.getAssigneeId(), team.nameOf(t.getAssigneeId()),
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
        return ChatInputParser.parseClock(s)
                .orElseThrow(() -> ApiException.badRequest(DashboardMessages.GIO_KHONG_HOP_LE.formatted(s)));
    }
}
