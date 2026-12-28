package vn.botnhacviec.planner.domain;

import java.time.LocalDateTime;

/** Một khoảng thời gian trong lịch: đã bận hoặc còn trống. */
public record AgendaSlot(LocalDateTime start, LocalDateTime end, String title, long id) {

    public boolean overlaps(LocalDateTime from, LocalDateTime to) {
        return from.isBefore(end) && start.isBefore(to);
    }

    @Override
    public String toString() {
        return start + " → " + end + " " + title;
    }
}
