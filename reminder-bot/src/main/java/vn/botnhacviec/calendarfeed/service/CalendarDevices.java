package vn.botnhacviec.calendarfeed.service;

import java.util.Optional;

/** Các thiết bị được nối lịch riêng. Gói kế hoạch giữ danh sách này và cài đặt interface. */
public interface CalendarDevices {

    /** Người sở hữu thiết bị có mã băm này. */
    Optional<Long> owner(String tokenHash);

    void revokeAll(long userId);
}
