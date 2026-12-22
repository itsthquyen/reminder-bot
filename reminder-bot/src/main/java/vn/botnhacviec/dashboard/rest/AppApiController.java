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
import vn.botnhacviec.dashboard.service.DashboardService;
import vn.botnhacviec.dashboard.service.DashboardService.AskResult;
import vn.botnhacviec.dashboard.service.DashboardService.CalendarEvent;
import vn.botnhacviec.dashboard.service.DashboardService.GroupDetail;
import vn.botnhacviec.dashboard.service.DashboardService.GroupSummary;
import vn.botnhacviec.dashboard.service.DashboardService.Me;
import vn.botnhacviec.dashboard.service.DashboardService.NoteDto;
import vn.botnhacviec.dashboard.service.DashboardService.Overview;
import vn.botnhacviec.dashboard.service.DashboardService.ReminderView;
import vn.botnhacviec.dashboard.service.DashboardService.Settings;
import vn.botnhacviec.dashboard.service.DashboardService.TaskView;
import vn.botnhacviec.reminder.service.ReminderService.Action;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/** API cho web dashboard. Mọi đường dẫn /api/app/** cần đăng nhập (xem {@link AuthInterceptor}). */
@RestController
@RequestMapping("/api/app")
public class AppApiController {

    private final DashboardService svc;

    public AppApiController(DashboardService svc) {
        this.svc = svc;
    }

    public record TextBody(String text) {
    }

    public record AssignBody(String text, Long assigneeId) {
    }

    public record SettingsBody(String digestTime, String quietFrom, String quietTo) {
    }

    @GetMapping("/me")
    public Me me(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.me(uid);
    }

    @GetMapping("/overview")
    public Overview overview(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.overview(uid);
    }

    // ---------------------------------------------------------------- nhắc việc

    @GetMapping("/reminders")
    public List<ReminderView> reminders(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.reminders(uid);
    }

    @PostMapping("/reminders")
    public ReminderView createReminder(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody TextBody b) {
        return svc.createReminder(uid, b.text());
    }

    @PutMapping("/reminders/{id}")
    public ReminderView editReminder(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id,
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
    public List<CalendarEvent> calendar(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,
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
        DashboardService.Photo p = svc.photo(uid, id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .contentType(MediaType.parseMediaType(p.type()))
                .body(p.data());
    }

    @PostMapping("/ask")
    public AskResult ask(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody TextBody b, jakarta.servlet.http.HttpServletRequest req) {
        return svc.ask(uid, b.text(),SessionTokens.sha256(req.getHeader("Authorization")));
    }

    // ---------------------------------------------------------------- nhóm

    @GetMapping("/groups")
    public List<GroupSummary> groups(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.groups(uid);
    }

    @GetMapping("/groups/{id}")
    public GroupDetail group(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        return svc.group(uid, id);
    }

    @PostMapping("/groups/{id}/tasks")
    public TaskView assign(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id,
                           @RequestBody AssignBody b) {
        return svc.assign(uid, id, b.text(), b.assigneeId());
    }

    @GetMapping("/tasks")
    public List<TaskView> myTasks(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.myTasks(uid);
    }

    @PostMapping("/tasks/{id}/done")
    public ResponseEntity<Void> taskDone(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        svc.changeTask(uid, id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks/{id}/cancel")
    public ResponseEntity<Void> taskCancel(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @PathVariable long id) {
        svc.changeTask(uid, id, false);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- cài đặt

    @GetMapping("/settings")
    public Settings settings(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return svc.settings(uid);
    }

    @PutMapping("/settings")
    public Settings updateSettings(@RequestAttribute(AuthInterceptor.USER_ID) Long uid, @RequestBody SettingsBody b) {
        return svc.updateSettings(uid, b.digestTime(), b.quietFrom(), b.quietTo());
    }
}
