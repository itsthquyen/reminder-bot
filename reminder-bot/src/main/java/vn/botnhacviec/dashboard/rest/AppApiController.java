package vn.botnhacviec.dashboard.rest;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.account.utils.SessionTokens;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.dashboard.dto.AskResultDto;
import vn.botnhacviec.dashboard.dto.CalendarEventDto;
import vn.botnhacviec.dashboard.dto.GroupDetailDto;
import vn.botnhacviec.dashboard.dto.GroupSummaryDto;
import vn.botnhacviec.dashboard.dto.MeDto;
import vn.botnhacviec.dashboard.dto.NoteDto;
import vn.botnhacviec.dashboard.dto.OverviewDto;
import vn.botnhacviec.dashboard.dto.PhotoDto;
import vn.botnhacviec.dashboard.dto.ReminderDto;
import vn.botnhacviec.dashboard.dto.SettingsDto;
import vn.botnhacviec.dashboard.dto.TaskDto;
import vn.botnhacviec.dashboard.service.DashboardService;
import vn.botnhacviec.dashboard.service.TeamDashboardService;
import vn.botnhacviec.reminder.service.ReminderService.Action;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/** API cho web dashboard. Mọi đường dẫn /api/app/** cần đăng nhập (xem {@link AuthInterceptor}). */
@RestController
@RequestMapping("/api/app")
public class AppApiController {

    private final DashboardService svc;
    private final TeamDashboardService teams;

    public AppApiController(DashboardService svc, TeamDashboardService teams) {
        this.svc = svc;
        this.teams = teams;
    }

    public record TextBody(String text) {
    }

    public record AssignBody(String text, Long assigneeId) {
    }

    public record SettingsBody(String digestTime, String quietFrom, String quietTo) {
    }

    @GetMapping("/me")
    public MeDto me(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.me(uid);
    }

    @GetMapping("/overview")
    public OverviewDto overview(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.overview(uid);
    }

    // ---------------------------------------------------------------- nhắc việc

    @GetMapping("/reminders")
    public List<ReminderDto> reminders(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.reminders(uid);
    }

    @PostMapping("/reminders")
    public ReminderDto createReminder(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody TextBody b) {
        return svc.createReminder(uid, b.text());
    }

    @PutMapping("/reminders/{id}")
    public ReminderDto editReminder(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id,
                                     @RequestBody TextBody b) {
        return svc.editReminder(uid, id, b.text());
    }

    @PostMapping("/reminders/{id}/done")
    public ResponseEntity<Void> done(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        svc.act(uid, id, Action.DONE);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/reminders/{id}")
    public ResponseEntity<Void> cancel(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        svc.act(uid, id, Action.CANCEL);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/calendar")
    public List<CalendarEventDto> calendar(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,
                                        @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return svc.calendar(uid, from, to);
    }

    // ---------------------------------------------------------------- ghi chú

    @GetMapping("/notes")
    public List<NoteDto> notes(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,
                               @RequestParam(required = false) String q) {
        return svc.notes(uid, q);
    }

    @PostMapping("/notes")
    public NoteDto addNote(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody TextBody b) {
        return svc.addNote(uid, b.text());
    }

    @DeleteMapping("/notes/{id}")
    public ResponseEntity<Void> deleteNote(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        svc.deleteNote(uid, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/notes/{id}/photo")
    public ResponseEntity<byte[]> photo(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        PhotoDto p = svc.photo(uid, id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .contentType(MediaType.parseMediaType(p.type()))
                .body(p.data());
    }

    @PostMapping("/ask")
    public AskResultDto ask(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody TextBody b, jakarta.servlet.http.HttpServletRequest req) {
        return svc.ask(uid, b.text(),SessionTokens.sha256(req.getHeader("Authorization")));
    }

    // ---------------------------------------------------------------- nhóm

    @GetMapping("/groups")
    public List<GroupSummaryDto> groups(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return teams.groups(uid);
    }

    @GetMapping("/groups/{id}")
    public GroupDetailDto group(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        return teams.group(uid, id);
    }

    @PostMapping("/groups/{id}/tasks")
    public TaskDto assign(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id,
                           @RequestBody AssignBody b) {
        return teams.assign(uid, id, b.text(), b.assigneeId());
    }

    @GetMapping("/tasks")
    public List<TaskDto> myTasks(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return teams.myTasks(uid);
    }

    @PostMapping("/tasks/{id}/done")
    public ResponseEntity<Void> taskDone(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        teams.changeTask(uid, id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks/{id}/cancel")
    public ResponseEntity<Void> taskCancel(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        teams.changeTask(uid, id, false);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- cài đặt

    @GetMapping("/settings")
    public SettingsDto settings(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.settings(uid);
    }

    @PutMapping("/settings")
    public SettingsDto updateSettings(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody SettingsBody b) {
        return svc.updateSettings(uid, b.digestTime(), b.quietFrom(), b.quietTo());
    }
}
