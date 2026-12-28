package vn.botnhacviec.dashboard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.dashboard.constants.DashboardCodes;
import vn.botnhacviec.dashboard.constants.DashboardLimits;
import vn.botnhacviec.dashboard.constants.DashboardMessages;
import vn.botnhacviec.dashboard.dto.AskResultDto;
import vn.botnhacviec.dashboard.dto.CalendarEventDto;
import vn.botnhacviec.dashboard.dto.ChannelAccountDto;
import vn.botnhacviec.dashboard.dto.MeDto;
import vn.botnhacviec.dashboard.dto.NoteDto;
import vn.botnhacviec.dashboard.dto.OverviewDto;
import vn.botnhacviec.dashboard.dto.PhotoDto;
import vn.botnhacviec.dashboard.dto.ReminderDto;
import vn.botnhacviec.dashboard.dto.SettingsDto;
import vn.botnhacviec.dashboard.dto.TaskDto;
import vn.botnhacviec.dashboard.service.DashboardService;
import vn.botnhacviec.dashboard.service.TeamDashboardService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.config.AiProperties;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.reminder.service.ReminderService.ActionOutcome;
import vn.botnhacviec.reminder.service.ReminderService.CreateOutcome;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;

import java.time.Duration;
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
    private final TeamDashboardService teams;

    private final UserService users;
    private final ReminderService reminders;
    private final NoteService notes;
    private final AssistantService assistant;
    private final ExpenseReportService expenseReportService;
    private final ChannelRegistry channels;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final TelegramProperties telegram;
    private final AiProperties aiSettings;

    public DashboardServiceImpl(UserService users, ReminderService reminders, NoteService notes, AssistantService assistant,
            ChannelRegistry channels, VietnameseTimeParser parser, TimeProvider time, TelegramProperties telegram, AiProperties aiSettings,
            ExpenseReportService expenseReportService, TeamDashboardService teams) {
        this.teams = teams;
        this.expenseReportService = expenseReportService;
        this.users = users;
        this.reminders = reminders;
        this.notes = notes;
        this.assistant = assistant;
        this.channels = channels;
        this.parser = parser;
        this.time = time;
        this.telegram = telegram;
        this.aiSettings = aiSettings;
    }

    @Override
    public AppUser user(long uid) {
        return users.find(uid).orElseThrow(() -> new ApiException(HttpCodes.UNAUTHORIZED, DashboardMessages.TAI_KHOAN_KHONG_CON_TON));
    }

    @Override
    public MeDto me(long uid) {
        AppUser u = user(uid);
        return new MeDto(u.getId(), u.getDisplayName() == null ? DashboardMessages.BAN : u.getDisplayName(), u.getTimezone(),
                assistant.aiEnabled(), telegram.username());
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
        return new OverviewDto(me(uid), todayList, up.stream().limit(DashboardLimits.UPCOMING_SHOWN).map(r -> view(r, zone, today)).toList(),
                teams.myTasks(uid), all.stream().limit(DashboardLimits.NOTES_SHOWN).map(n -> note(n, zone)).toList(), up.size(), all.size(),
                teams.groups(uid).size());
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
        if (to.isBefore(from) || Duration.between(from.atStartOfDay(), to.atStartOfDay()).toDays() > DashboardLimits.MAX_CALENDAR_DAYS) {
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
                        DashboardCodes.PENDING, null));
                next = rule.afterOccurrence(next);
            }
        }
        for (TaskDto t : teams.myTasks(uid)) {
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
        List<NoteView> list = q == null || q.isBlank() ? notes.all(uid) : notes.lookup(uid,u.zone(),q,DashboardLimits.SEARCH_RESULTS);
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
    public SettingsDto settings(long uid) {
        AppUser u = user(uid);
        UserContext ctx = users.contextOf(uid);
        List<ChannelAccountDto> accs = users.accountsOf(uid).stream()
                .map(a -> new ChannelAccountDto(a.getChannel().name(), a.getUsername(), a.isDmOpen(), a.isPrimary())).toList();
        return new SettingsDto(u.getDisplayName(), u.getTimezone(), t(u.getDigestTime()), t(u.getQuietFrom()),
                t(u.getQuietTo()), ctx.personal().effectivePlan(time.now()).name(), assistant.aiEnabled(),
                assistant.aiEnabled() ? aiSettings.model() : null, accs);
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
