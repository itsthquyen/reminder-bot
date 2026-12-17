package vn.botnhacviec.common;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Lấy thời gian hiện tại qua {@link Clock} để test điều khiển được thời gian. */
@Component
public class TimeProvider {

    private final Clock clock;

    public TimeProvider(Clock clock) {
        this.clock = clock;
    }

    public Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    public LocalDateTime nowIn(ZoneId zone) {
        return LocalDateTime.ofInstant(now(), zone);
    }
}
