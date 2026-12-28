package vn.botnhacviec.calendarfeed.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.calendarfeed.constants.CalendarFeedCodes;
import vn.botnhacviec.calendarfeed.constants.CalendarFeedConstants;
import vn.botnhacviec.calendarfeed.constants.CalendarFeedMessages;
import vn.botnhacviec.calendarfeed.constants.CalendarFeedWords;
import vn.botnhacviec.calendarfeed.domain.CalendarFeed;
import vn.botnhacviec.calendarfeed.service.CalendarFeedService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;

import static vn.botnhacviec.calendarfeed.constants.CalendarFeedPatterns.*;

/** “Nối lịch với iPhone”, “thêm vào lịch điện thoại luôn”. */
@Service
public class CalendarFeedHandlerImpl implements FeatureHandler {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final String ONE = "ONE";

    private final CalendarFeedService feeds;
    private final ReminderService reminders;
    private final ConversationFocusService focus;
    private final FeatureContextService contexts;

    public CalendarFeedHandlerImpl(CalendarFeedService feeds, ReminderService reminders, ConversationFocusService focus, FeatureContextService contexts) {
        this.feeds = feeds;
        this.reminders = reminders;
        this.focus = focus;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.CALENDAR_FEED;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        return connect(message).or(() -> one(message));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        return handle(message).or(() -> settings(message)).or(() -> help(message));
    }

    private void open(FeatureMessage message, String step) {
        contexts.open(message.accountId(), kind(), step, "");
    }

    // ------------------------------------------------------------------ nối cả lịch

    private Optional<FeatureResult> connect(FeatureMessage message) {
        String said = message.folded();
        Matcher connect = CONNECT.matcher(said);
        if (connect.matches()) {
            String device = "";
            for (int i = 1; i <= connect.groupCount(); i++) if (connect.group(i) != null) device = message.original(connect, i);
            open(message, "");
            return Optional.of(FeatureResult.of(CalendarFeedCodes.CALENDAR_CONNECT).with(ResultFields.DEVICE, device)
                    .say(CalendarFeedMessages.START.formatted(device)));
        }
        if (GIVE_LINK.matcher(said).matches() && (said.contains(CalendarFeedWords.LICH)
                || talking(message))) return Optional.of(link(message, CalendarFeedCodes.CALENDAR_FEED_CREATE));
        return Optional.empty();
    }

    private boolean talking(FeatureMessage message) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind()).isPresent();
    }

    private FeatureResult link(FeatureMessage message, String action) {
        open(message, "");
        return FeatureResult.of(action).say(CalendarFeedMessages.LINK.formatted(feeds.link(feeds.open(message.userId()))));
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        if (LINK_AGAIN.matcher(said).matches()) return Optional.of(link(message, CalendarFeedCodes.CALENDAR_FEED_SHOW));
        if (TITLES_OFF.matcher(said).matches()) return Optional.of(set(message, f -> f.setShowTitles(false),
                CalendarFeedMessages.TITLES_OFF).with(ResultFields.TITLES, false));
        if (TITLES_ON.matcher(said).matches()) return Optional.of(set(message, f -> f.setShowTitles(true), CalendarFeedMessages.TITLES_ON)
                .with(ResultFields.TITLES, true));
        if (TIMETABLE.matcher(said).matches()) return Optional.of(set(message, f -> f.setWithTimetable(true),
                CalendarFeedMessages.TIMETABLE_ON).with(ResultFields.TIMETABLE, true));
        if (NO_MEDICINE.matcher(said).matches()) return Optional.of(set(message, f -> f.setWithMedicine(false),
                CalendarFeedMessages.MEDICINE_OFF).with(ResultFields.MEDICINE, false));
        if (ROTATE.matcher(said).matches()) {
            open(message, "");
            return Optional.of(FeatureResult.of(CalendarFeedCodes.CALENDAR_FEED_ROTATE)
                    .say(CalendarFeedMessages.ROTATED.formatted(feeds.link(feeds.rotate(message.userId())))));
        }
        if (REVOKE.matcher(said).matches()) {
            feeds.revoke(message.userId());
            return Optional.of(FeatureResult.of(CalendarFeedCodes.CALENDAR_FEED_REVOKE).say(CalendarFeedMessages.REVOKED));
        }
        if (LAST_READ.matcher(said).matches()) return Optional.of(status(message).with(ResultFields.FIELD, "last_read"));
        if (STATUS.matcher(said).matches() || ON_DEVICE.matcher(said).matches()) return Optional.of(status(message));
        if (DONE.matcher(said).matches()) return Optional.of(status(message).as(CalendarFeedCodes.ACK));
        if (ONLY_WORK.matcher(said).matches()) return Optional.of(FeatureResult.ask(CalendarFeedMessages.ASK_ONLY_WORK));
        return PAUSE.matcher(said).matches() ? Optional.of(FeatureResult.ask(CalendarFeedMessages.ASK_PAUSE)) : Optional.empty();
    }

    private FeatureResult set(FeatureMessage message, Consumer<CalendarFeed> change, String text) {
        feeds.change(message.userId(), change);
        open(message, "");
        return FeatureResult.of(CalendarFeedCodes.CALENDAR_FEED_SET).say(text);
    }

    private FeatureResult status(FeatureMessage message) {
        open(message, "");
        var result = FeatureResult.of(CalendarFeedCodes.CALENDAR_STATUS);
        var feed = feeds.feed(message.userId());
        if (feed.isEmpty()) return result.say(CalendarFeedMessages.STATUS_NONE);
        String read = feed.get().getLastReadAt() == null ? CalendarFeedMessages.NEVER_READ
                : CalendarFeedMessages.READ_AT.formatted(moment(message, feed.get().getLastReadAt()));
        return result.say(CalendarFeedMessages.STATUS.formatted(moment(message, feed.get().getCreatedAt()), read));
    }

    private static String moment(FeatureMessage message, long seconds) {
        return MOMENT.format(LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), message.context().user().zone()));
    }

    // ------------------------------------------------------------------ vài lịch lẻ

    private Optional<FeatureResult> one(FeatureMessage message) {
        String said = message.folded();
        if (EXPORT_WEEK.matcher(said).matches()) return Optional.of(week(message));
        Matcher share = SHARE_ONE.matcher(said);
        if (share.matches()) return latest(message).map(r -> export(message, r).with(ResultFields.SHARE, message.original(share, 1))
                .say(text(message, r) + CalendarFeedMessages.SHARE.formatted(message.original(share, 1))));
        if (ON_DEVICE.matcher(said).matches()) return Optional.of(status(message));
        if (LEAVE.matcher(said).matches()) return Optional.of(FeatureResult.of(CalendarFeedCodes.NONE).say(CalendarFeedMessages.LEFT_IN_BOT));
        if (ADD_ONE.matcher(said).matches()) return latest(message).map(r -> export(message, r));
        if (!RECURRING_TOO.matcher(said).matches() || !contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(ONE))
                .isPresent()) return Optional.empty();
        var repeating = reminders.upcoming(message.userId()).stream().filter(Reminder::isRecurring).toList();
        return Optional.of(FeatureResult.of(CalendarFeedCodes.CALENDAR_EXPORT_ONE).with(ResultFields.RECURRING, true)
                .say(repeating.isEmpty() ? CalendarFeedMessages.NO_REMINDER
                : CalendarFeedMessages.ONE.formatted(repeating.getFirst().getContent(),
                        feeds.linkFor(message.userId(), repeating.stream().map(Reminder::getId).toList()),
                        CalendarFeedConstants.ONE_TIME_TTL.toHours())));
    }

    /** Lịch vừa nói tới, hoặc lịch mới đặt nhất. */
    private Optional<Reminder> latest(FeatureMessage message) {
        var touched = focus.get(message.accountId(), FocusSlot.RECENT_ITEM, RecentItem.class);
        Long recent = touched == null ? null : touched.reminder();
        var upcoming = reminders.upcoming(message.userId());
        return upcoming.stream().filter(r -> r.getId().equals(recent)).findFirst().or(() -> upcoming.stream().max(Comparator.comparing(Reminder::getId)));
    }

    private String text(FeatureMessage message, Reminder r) {
        return CalendarFeedMessages.ONE.formatted(r.getContent(), feeds.linkFor(message.userId(), List.of(r.getId())),
                CalendarFeedConstants.ONE_TIME_TTL.toHours());
    }

    private FeatureResult export(FeatureMessage message, Reminder r) {
        open(message, ONE);
        return FeatureResult.of(CalendarFeedCodes.CALENDAR_EXPORT_ONE).with(ResultFields.ITEM, r.getContent()).say(text(message, r));
    }

    private FeatureResult week(FeatureMessage message) {
        Instant now = message.now().atZone(message.context().user().zone()).toInstant();
        var ids = reminders.inRange(message.userId(), now, now.plus(Duration.ofDays(CalendarFeedConstants.WEEK_DAYS))).stream().map(Reminder::getId).toList();
        open(message, ONE);
        return FeatureResult.of(CalendarFeedCodes.CALENDAR_EXPORT_RANGE).with(ResultFields.RANGE, "week").say(ids.isEmpty() ? CalendarFeedMessages.NO_REMINDER
                : CalendarFeedMessages.RANGE.formatted(CalendarFeedMessages.THIS_WEEK, feeds.linkFor(message.userId(), ids),
                        CalendarFeedConstants.ONE_TIME_TTL.toHours()));
    }

    // ------------------------------------------------------------------ giải thích

    private Optional<FeatureResult> help(FeatureMessage message) {
        String said = message.folded();
        Matcher device = HELP_DEVICE.matcher(said);
        if (device.matches()) return Optional.of(help(message, null, CalendarFeedMessages.HELP_DEVICE).with(ResultFields.DEVICE, message.original(device, 1)));
        if (HELP_ONE_WAY.matcher(said).matches()) return Optional.of(help(message, "one_way", CalendarFeedMessages.HELP_ONE_WAY));
        if (HELP_DELAY.matcher(said).matches()) return Optional.of(help(message, "delay", CalendarFeedMessages.HELP_DELAY));
        if (HELP_LUNAR.matcher(said).matches()) return Optional.of(help(message, "lunar", CalendarFeedMessages.HELP_LUNAR));
        if (HELP_PRIVACY.matcher(said).matches()) return Optional.of(help(message, "privacy", CalendarFeedMessages.HELP_PRIVACY));
        if (HELP_SHARE.matcher(said).matches()) return Optional.of(help(message, "share", CalendarFeedMessages.HELP_SHARE));
        if (HELP_ERROR.matcher(said).matches()) return Optional.of(help(message, "error", CalendarFeedMessages.HELP_ERROR));
        if (HELP_TIMEZONE.matcher(said).matches()) return Optional.of(help(message, "timezone", CalendarFeedMessages.HELP_TIMEZONE));
        if (HELP_DUPLICATE.matcher(said).matches()) return Optional.of(help(message, "duplicate", CalendarFeedMessages.HELP_DUPLICATE));
        if (HELP_NEW_DEVICE.matcher(said).matches()) return Optional.of(help(message, "new_device", CalendarFeedMessages.HELP_NEW_DEVICE));
        return HELP_REMOVE.matcher(said).matches() ? Optional.of(help(message, "remove", CalendarFeedMessages.HELP_REMOVE)) : Optional.empty();
    }

    private FeatureResult help(FeatureMessage message, String topic, String text) {
        open(message, "");
        return FeatureResult.of(CalendarFeedCodes.CALENDAR_HELP).with(ResultFields.TOPIC, topic).say(text);
    }
}
