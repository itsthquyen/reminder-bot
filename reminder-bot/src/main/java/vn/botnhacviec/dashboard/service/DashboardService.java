package vn.botnhacviec.dashboard.service;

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
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;
import java.util.List;

/** Ghép dữ liệu cho web dashboard. Mọi thao tác đều kiểm tra quyền theo người dùng đang đăng nhập. */
public interface DashboardService {














    // ================================================================== chung
    AppUser user(long uid);

    MeDto me(long uid);

    OverviewDto overview(long uid);

    // ================================================================== nhắc việc
    List<ReminderDto> reminders(long uid);

    ReminderDto createReminder(long uid, String text);

    ReminderDto editReminder(long uid, long id, String text);

    void act(long uid, long id, Action action);

    /** Lịch: nhắc (kể cả các lần của nhắc lặp) + hạn việc nhóm, trong khoảng ngày [from, to]. */
    List<CalendarEventDto> calendar(long uid, LocalDate from, LocalDate to);

    // ================================================================== ghi chú
    List<NoteDto> notes(long uid, String q);

    NoteDto addNote(long uid, String text);

    void deleteNote(long uid, long id);

    /** Ảnh của ghi chú: lấy từ bản sao lưu, không có thì tải lại từ nền tảng chat. */
    PhotoDto photo(long uid, long id);

    AskResultDto ask(long uid, String question,String session);

    // ================================================================== nhóm
    List<GroupSummaryDto> groups(long uid);

    GroupDetailDto group(long uid, long groupId);

    /** Giao việc từ web: "làm slide thứ 5 20h" + người được giao (mặc định: chính mình). Báo vào nhóm chat. */
    TaskDto assign(long uid, long groupId, String text, Long assigneeId);

    void changeTask(long uid, long taskId, boolean done);

    List<TaskDto> myTasks(long uid);

    // ================================================================== cài đặt
    SettingsDto settings(long uid);

    SettingsDto updateSettings(long uid, String digest, String quietFrom, String quietTo);
}
