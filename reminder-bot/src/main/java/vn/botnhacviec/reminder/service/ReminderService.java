package vn.botnhacviec.reminder.service;

import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Nghiệp vụ nhắc việc: tạo, liệt kê, xóa, sửa, hoãn, đánh dấu xong. Không biết gì về nền tảng chat. */
public interface ReminderService {

    // ------------------------------------------------------------------ tạo

    sealed interface CreateOutcome {
        record Created(Reminder reminder, boolean fireAdjusted) implements CreateOutcome {
        }

        record LimitReached(String reason) implements CreateOutcome {
        }
    }

    /** SNOOZE_10 chỉ còn trên các tin gửi trước 30/12/2026. KEEP là giữ nguyên, đừng hỏi nữa. */
    enum Action {
        DONE, SNOOZE_10, SNOOZE_15, SNOOZE_60, TONIGHT, MORNING, TOMORROW, CANCEL, KEEP;

        public boolean snooze() {
            return this != DONE && this != CANCEL && this != KEEP;
        }
    }

    sealed interface ActionOutcome {
        record Ok(Reminder reminder, Instant newTime) implements ActionOutcome {
        }

        record NotFound() implements ActionOutcome {
        }
    }

    CreateOutcome create(UserContext ctx, ParseResult parsed, String sourceText);

    CreateOutcome create(UserContext ctx,ParseResult parsed,String sourceText,Long debtId);

    // ------------------------------------------------------------------ đọc

    /** Danh sách việc sắp tới, theo thứ tự thời gian. Số thứ tự hiển thị = vị trí trong danh sách + 1. */
    List<Reminder> upcoming(Long userId);

    List<Reminder> today(AppUser user);

    // ------------------------------------------------------------------ thay đổi
    boolean cancelUnchanged(Long userId, java.util.Map<Long, Instant> versions);

    /**
     * Sửa nhắc số {@code index}: đổi thời gian theo câu mới; nếu câu mới có nội dung thì đổi luôn nội dung.
     */
    Optional<Reminder> edit(AppUser user, int index, ParseResult parsed);

    /** Sửa theo id (dùng cho web). Chỉ chủ của nhắc, và nhắc còn đang chờ. */
    Optional<Reminder> editUnchanged(AppUser user,long id,ParseResult parsed,Instant expected);

    /** Sửa đúng phần được nêu, phần để null giữ nguyên. setRule cho biết rule có được dùng không. */
    Optional<Reminder> change(AppUser user, long id, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content);

    /** Tách một thứ trong tuần ra giờ riêng: lịch cũ giữ các thứ còn lại, thứ này thành một lịch mới. */
    Optional<CreateOutcome> splitDay(UserContext ctx, long id, java.time.DayOfWeek day, java.time.LocalTime at);

    Optional<Reminder> editById(AppUser user, long id, ParseResult parsed);

    /** Nhắc của người dùng có thời điểm việc trong khoảng [from, to) — cho lịch. */
    List<Reminder> inRange(Long userId, Instant from, Instant to);

    boolean changeOccurrence(AppUser user,long id,java.time.LocalDateTime next);

    /** Lịch của người dùng, kể cả lịch đã nhắc xong. */
    Optional<Reminder> any(Long userId, long id);

    /** Nhắc lại việc vừa tới giờ vào lúc khác. Lịch lặp giữ nguyên, chỉ thêm một lời nhắc cho lần này. */
    Optional<Reminder> postpone(AppUser user, long id, LocalDateTime at);

    /** Xử lý nút bấm trên tin nhắn. Chỉ chủ của nhắc mới thao tác được. */
    ActionOutcome act(AppUser user, long reminderId, Action action);
}
