package vn.botnhacviec.planner.utils;

import vn.botnhacviec.planner.domain.Board.Shift;

import java.time.Duration;
import java.time.Instant;

/** Hàng chờ của một ca trực. */
public final class ShiftQueue {

    private static final Duration OFFER = Duration.ofMinutes(30);

    private ShiftQueue() {
    }

    /** Bỏ lượt đã hết hạn, rồi giữ chỗ cho người đứng đầu nếu ca còn trống. */
    public static void advance(Shift shift,Instant now) {
        if(shift.offerUntil!=null && !now.isBefore(shift.offerUntil)) {
            if(!shift.queue.isEmpty()) shift.queue.removeFirst();
            shift.offerUntil=null;
        }
        if(shift.offerUntil==null && !shift.queue.isEmpty() && shift.assigned.size()<shift.capacity)
            shift.offerUntil=now.plus(OFFER);
    }
}
