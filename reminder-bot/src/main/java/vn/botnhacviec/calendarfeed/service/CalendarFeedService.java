package vn.botnhacviec.calendarfeed.service;

import vn.botnhacviec.calendarfeed.domain.CalendarFeed;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Xuất lịch ra định dạng iCalendar để xem trên điện thoại. Chỉ một chiều. */
public interface CalendarFeedService {

    Optional<CalendarFeed> feed(long userId);

    /** Lấy đường dẫn đang dùng, chưa có thì tạo. */
    CalendarFeed open(long userId);

    /** Đổi đường dẫn, đường dẫn cũ hết dùng được. */
    CalendarFeed rotate(long userId);

    void revoke(long userId);

    CalendarFeed change(long userId, Consumer<CalendarFeed> change);

    String link(CalendarFeed feed);

    /** Nội dung lịch của đường dẫn này, rỗng nếu đường dẫn không đúng hoặc đã tắt. */
    Optional<String> read(String token);

    /** Đường dẫn tải vài lịch lẻ, hết hạn sau một ngày. */
    String linkFor(long userId, List<Long> reminderIds);

    Optional<String> readOnce(String token);
}
