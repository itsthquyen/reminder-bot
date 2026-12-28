package vn.botnhacviec.calendarfeed.rest;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.calendarfeed.service.CalendarFeedService;

import java.util.Optional;

/** Đường dẫn lịch công khai: ai có mã thì đọc được, mã đủ dài để không đoán được. */
@RestController
public class CalendarFeedController {

    private static final String CALENDAR = "text/calendar; charset=utf-8";

    private final CalendarFeedService feeds;

    public CalendarFeedController(CalendarFeedService feeds) {
        this.feeds = feeds;
    }

    @GetMapping("/lich/{token}.ics")
    public ResponseEntity<String> feed(@PathVariable String token) {
        return answer(feeds.read(token));
    }

    @GetMapping("/lich/le/{token}.ics")
    public ResponseEntity<String> once(@PathVariable String token) {
        return answer(feeds.readOnce(token));
    }

    private static ResponseEntity<String> answer(Optional<String> calendar) {
        return calendar.map(text -> ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, CALENDAR).header("X-Robots-Tag", "noindex")
                .header("Referrer-Policy", "no-referrer")
                .cacheControl(CacheControl.noStore()).body(text)).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
