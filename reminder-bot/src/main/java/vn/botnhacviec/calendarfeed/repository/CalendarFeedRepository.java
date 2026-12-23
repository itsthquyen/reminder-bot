package vn.botnhacviec.calendarfeed.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.calendarfeed.domain.CalendarFeed;

import java.util.Optional;

public interface CalendarFeedRepository extends JpaRepository<CalendarFeed, Long> {

    Optional<CalendarFeed> findByTokenHash(String tokenHash);
}
