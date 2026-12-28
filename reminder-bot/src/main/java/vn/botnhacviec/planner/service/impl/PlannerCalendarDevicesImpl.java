package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.calendarfeed.service.CalendarDevices;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;

import java.util.Optional;

@Service
public class PlannerCalendarDevicesImpl implements CalendarDevices {

    private final PlannerBoardRepository board;

    public PlannerCalendarDevicesImpl(PlannerBoardRepository board) {
        this.board = board;
    }

    @Override
    public Optional<Long> owner(String tokenHash) {
        return board.owner(tokenHash);
    }

    @Override
    public void revokeAll(long userId) {
        board.revokeAll(userId);
    }
}
