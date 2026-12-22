package vn.botnhacviec.dashboard.service;

import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;
import java.util.List;

/** Ghép dữ liệu cho web dashboard. Mọi thao tác đều kiểm tra quyền theo người dùng đang đăng nhập. */
public interface DashboardService {

    // ================================================================== DTO

    record Me(long id, String name, String timezone, boolean aiEnabled, String botUsername) {
    }

    record ReminderView(long id, String content, String at, String when, boolean recurring,
                               String recurrence, String remindBefore, String status) {
    }

    record CalendarEvent(String type, long id, String title, String start, String status, String group) {
    }

    record NoteDto(long id, String kind, String content, String aiText, String createdAt, boolean photo) {
    }

    record TaskView(long id, String title, Long assigneeId, String assignee, String deadline,
                           String deadlineAt, String status, String group, Long groupId) {
    }

    record GroupSummary(long id, String name, String role, int open, long overdue, int done7) {
    }

    record Member(long userId, String name, String role) {
    }

    record GroupDetail(long id, String name, String role, List<Member> members, List<TaskView> tasks) {
    }

    record Overview(Me me, List<ReminderView> today, List<ReminderView> upcoming, List<TaskView> myTasks,
                           List<NoteDto> recentNotes, long pendingCount, long noteCount, int groupCount) {
    }

    record Account(String channel, String username, boolean dmOpen, boolean primary) {
    }

    record Settings(String name, String timezone, String digestTime, String quietFrom, String quietTo,
                           String plan, boolean aiEnabled, String aiModel, List<Account> accounts) {
    }

    record AskResult(List<String> texts, List<Long> photos) {
    }

    record Photo(byte[] data, String type) {
    }

    // ================================================================== chung
    AppUser user(long uid);

    Me me(long uid);

    Overview overview(long uid);

    // ================================================================== nhắc việc
    List<ReminderView> reminders(long uid);

    ReminderView createReminder(long uid, String text);

    ReminderView editReminder(long uid, long id, String text);

    void act(long uid, long id, Action action);

    /** Lịch: nhắc (kể cả các lần của nhắc lặp) + hạn việc nhóm, trong khoảng ngày [from, to]. */
    List<CalendarEvent> calendar(long uid, LocalDate from, LocalDate to);

    // ================================================================== ghi chú
    List<NoteDto> notes(long uid, String q);

    NoteDto addNote(long uid, String text);

    void deleteNote(long uid, long id);

    /** Ảnh của ghi chú: lấy từ bản sao lưu, không có thì tải lại từ nền tảng chat. */
    Photo photo(long uid, long id);

    AskResult ask(long uid, String question,String session);

    // ================================================================== nhóm
    List<GroupSummary> groups(long uid);

    GroupDetail group(long uid, long groupId);

    /** Giao việc từ web: "làm slide thứ 5 20h" + người được giao (mặc định: chính mình). Báo vào nhóm chat. */
    TaskView assign(long uid, long groupId, String text, Long assigneeId);

    void changeTask(long uid, long taskId, boolean done);

    List<TaskView> myTasks(long uid);

    // ================================================================== cài đặt
    Settings settings(long uid);

    Settings updateSettings(long uid, String digest, String quietFrom, String quietTo);
}
