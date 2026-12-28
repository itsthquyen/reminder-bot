package vn.botnhacviec.calendarfeed.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.calendarfeed.constants.CalendarFeedConstants;
import vn.botnhacviec.calendarfeed.constants.CalendarFeedMessages;
import vn.botnhacviec.calendarfeed.domain.CalendarFeed;
import vn.botnhacviec.calendarfeed.repository.CalendarFeedRepository;
import vn.botnhacviec.calendarfeed.service.CalendarDevices;
import vn.botnhacviec.calendarfeed.service.CalendarFeedService;
import vn.botnhacviec.calendarfeed.utils.IcsWriter;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.common.utils.SessionTokens;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.timetable.service.TimetableService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@Transactional
public class CalendarFeedServiceImpl implements CalendarFeedService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CalendarDevices devices;
    private final CalendarFeedRepository feeds;
    private final ReminderService reminders;
    private final TimetableService timetable;
    private final AppUserRepository users;
    private final CryptoService crypto;
    private final AppProperties props;
    private final TimeProvider time;

    public CalendarFeedServiceImpl(CalendarFeedRepository feeds, ReminderService reminders, TimetableService timetable, AppUserRepository users,
                                   CryptoService crypto, AppProperties props, TimeProvider time, CalendarDevices devices) {
        this.devices = devices;
        this.feeds = feeds;
        this.reminders = reminders;
        this.timetable = timetable;
        this.users = users;
        this.crypto = crypto;
        this.props = props;
        this.time = time;
    }

    private static String token() {
        byte[] bytes = new byte[CalendarFeedConstants.TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CalendarFeed> feed(long userId) {
        return feeds.findById(userId);
    }

    @Override
    public CalendarFeed open(long userId) {
        return feeds.findById(userId).orElseGet(() -> {
            String token = token();
            return feeds.save(new CalendarFeed(userId, token, SessionTokens.sha256(token), time.now().getEpochSecond()));
        });
    }

    @Override
    public CalendarFeed rotate(long userId) {
        String token = token();
        return change(userId, f -> f.renew(token, SessionTokens.sha256(token), time.now().getEpochSecond()));
    }

    @Override
    public void revoke(long userId) {
        devices.revokeAll(userId);
        feeds.findById(userId).ifPresent(feeds::delete);
    }

    @Override
    public CalendarFeed change(long userId, Consumer<CalendarFeed> change) {
        var feed = open(userId);
        change.accept(feed);
        return feeds.save(feed);
    }

    private String base() {
        return props.baseUrl().replaceAll("/+$", "");
    }

    @Override
    public String link(CalendarFeed feed) {
        return base() + CalendarFeedConstants.PATH + feed.getToken() + CalendarFeedConstants.FILE_SUFFIX;
    }

    @Override
    public Optional<String> read(String token) {
        var hash = SessionTokens.sha256(token);
        var feed = feeds.findByTokenHash(hash).or(() -> devices.owner(hash).flatMap(feeds::findById));
        var user = feed.flatMap(f -> users.findById(f.getUserId()));
        if (user.isEmpty()) return Optional.empty();
        feed.get().setLastReadAt(time.now().getEpochSecond());
        feeds.save(feed.get());
        return Optional.of(write(feed.get(), user.get()));
    }

    private String write(CalendarFeed feed, AppUser user) {
        var ics = new IcsWriter(CalendarFeedMessages.CALENDAR_NAME);
        LocalDateTime now = time.nowIn(user.zone());
        for (Reminder r : reminders.upcoming(user.getId())) {
            if (!feed.isWithMedicine() && ChatLanguage.fold(r.getContent()).startsWith(CalendarFeedConstants.MEDICINE_PREFIX)) continue;
            add(ics, r, user, now, feed.isShowTitles());
        }
        if (!feed.isWithTimetable()) return ics.finish();
        for (int i = 0; i < CalendarFeedConstants.DAYS_AHEAD; i++) {
            LocalDate day = now.toLocalDate().plusDays(i);
            for (var c : timetable.on(user.getId(), day)) {
                Instant from = c.start().atZone(user.zone()).toInstant();
                ics.event("tkb-" + c.slotId() + "-" + day + "@botnhacviec", feed.isShowTitles() ? c.title()
                        : CalendarFeedMessages.BUSY, feed.isShowTitles() ? c.place() : null, from,
                        from.plus(Duration.ofMinutes(CalendarFeedConstants.EVENT_MINUTES)), time.now(), false);
            }
        }
        return ics.finish();
    }

    /** Lịch lặp được trải ra từng lần, nhờ vậy lịch âm cũng hiện đúng ngày dương. */
    private void add(IcsWriter ics, Reminder r, AppUser user, LocalDateTime now, boolean titles) {
        var rule = r.recurrenceRule();
        LocalDateTime at = LocalDateTime.ofInstant(r.getEventAt(), user.zone());
        LocalDateTime last = now.plusDays(CalendarFeedConstants.DAYS_AHEAD);
        for (int i = 0; i < CalendarFeedConstants.MAX_REPEATS && at.isBefore(last); i++) {
            Instant from = at.atZone(user.zone()).toInstant();
            ics.event("nhac-" + r.getId() + "-" + from.getEpochSecond() + "@botnhacviec", titles ? r.getContent() : CalendarFeedMessages.BUSY, null, from,
                    from.plus(Duration.ofMinutes(r.getDurationMinutes()==null ? CalendarFeedConstants.EVENT_MINUTES
                            : r.getDurationMinutes())), time.now(), false);
            if (rule == null) return;
            at = rule.afterOccurrence(at);
        }
    }

    // ------------------------------------------------------------------ vài lịch lẻ

    /** Đường dẫn tự chứa người dùng, mã lịch và hạn dùng, được mã hóa nên không sửa được. */
    @Override
    public String linkFor(long userId, List<Long> reminderIds) {
        long until = time.now().plus(CalendarFeedConstants.ONE_TIME_TTL).getEpochSecond();
        String plain = userId + ":" + until + ":" + reminderIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(crypto.encrypt(plain.getBytes(StandardCharsets.UTF_8)));
        return base() + CalendarFeedConstants.ONE_PATH + token + CalendarFeedConstants.FILE_SUFFIX;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> readOnce(String token) {
        String[] parts;
        try {
            parts = new String(crypto.decrypt(Base64.getUrlDecoder().decode(token)), StandardCharsets.UTF_8).split(":");
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        if (parts.length != 3 || Long.parseLong(parts[1]) < time.now().getEpochSecond()) return Optional.empty();
        var user = users.findById(Long.valueOf(parts[0]));
        if (user.isEmpty()) return Optional.empty();
        var ics = new IcsWriter(CalendarFeedMessages.CALENDAR_NAME);
        for (String id : Arrays.asList(parts[2].split(","))) reminders.any(user.get().getId(), Long.parseLong(id))
                .ifPresent(r -> add(ics, r, user.get(), time.nowIn(user.get().zone()), true));
        return Optional.of(ics.finish());
    }
}
