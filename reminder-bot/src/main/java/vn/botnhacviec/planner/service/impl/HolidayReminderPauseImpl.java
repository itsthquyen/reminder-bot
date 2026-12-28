package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.reminder.service.ReminderPause;

import java.time.Instant;

/** Đang trong kỳ nghỉ đã khai ở /plan thì không nhắc, trừ những việc người dùng để ngoại lệ. */
@Service
public class HolidayReminderPauseImpl implements ReminderPause {

    private final PlannerBoardRepository board;

    public HolidayReminderPauseImpl(PlannerBoardRepository board) {
        this.board = board;
    }

    @Override
    public boolean skip(long userId, Instant fireAt, String foldedContent) {
        return board.skip(userId, fireAt, foldedContent);
    }
}
