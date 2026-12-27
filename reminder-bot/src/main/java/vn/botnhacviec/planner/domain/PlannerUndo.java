package vn.botnhacviec.planner.domain;

import vn.botnhacviec.reminder.domain.Reminder;

import java.time.Instant;
import java.util.List;

/** Đủ dữ liệu để trả lại trạng thái trước lần lưu gần nhất. */
public record PlannerUndo(String code, long user, String chat, long revision, String label, Board before, List<Change> changes) {

    /** {@code before} là null khi lịch vừa được tạo. */
    public record Change(Mark before, Mark after) {
    }

    public record Mark(long id, Instant event, Instant fire, Integer remindBefore, Integer duration, int buffer, Reminder.Status status) {

        public static Mark of(Reminder r) {
            return new Mark(r.getId(), r.getEventAt(), r.getFireAt(), r.getRemindBeforeMinutes(), r.getDurationMinutes(), r.getBufferMinutes(), r.getStatus());
        }

        public void restore(Reminder r) {
            r.schedule(event, fire);
            r.setRemindBeforeMinutes(remindBefore);
            r.setWindow(duration, buffer);
            r.setStatus(status);
        }
    }
}
