package vn.botnhacviec.ainews.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.AiNewsMessages;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.Reader;
import vn.botnhacviec.ainews.dto.Story;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.ainews.repository.NewsReaderRepository;
import vn.botnhacviec.ainews.service.NewsDelivery;
import vn.botnhacviec.ainews.utils.NewsWords;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.webpush.service.WebPushService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NewsDeliveryImpl implements NewsDelivery {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.AI_NEWS.key() + ":";
    /** Gửi không được thì nghỉ bấy lâu rồi mới thử lại người đó. */
    private static final Duration PAUSE = Duration.ofMinutes(10);
    private static final Comparator<Story> IMPORTANT = Comparator.comparingInt(Story::score).thenComparingLong(Story::firstAt).reversed();

    private final AiNewsRepository news;
    private final NewsReaderRepository readers;
    private final AppUserRepository users;
    private final UserNotificationService notifications;
    private final WebPushService push;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final Map<Long, Instant> paused = new ConcurrentHashMap<>();

    public NewsDeliveryImpl(AiNewsRepository news, NewsReaderRepository readers, AppUserRepository users, UserNotificationService notifications,
            WebPushService push, TimeProvider time, TransactionTemplate tx) {
        this.news = news;
        this.readers = readers;
        this.users = users;
        this.notifications = notifications;
        this.push = push;
        this.time = time;
        this.tx = tx;
    }

    /** Một chuyện sắp gửi và cách gửi: vì là tin lớn, hay vì có từ khóa. */
    private record Pick(Story story, String way) {
    }

    @Override
    public int deliver() {
        var enabled = readers.findEnabled();
        if (enabled.isEmpty()) return 0;
        Instant now = time.now();
        var recent = news.findStories(now.minus(AiNewsConstants.DIGEST_LOOK_BACK).getEpochSecond());
        int sent = 0;
        for (Reader reader : enabled) {
            if (paused.getOrDefault(reader.userId(), Instant.EPOCH).isAfter(now)) continue;
            var user = users.findById(reader.userId());
            if (user.isEmpty()) continue;
            var mine = recent.stream().filter(s -> s.firstAt() >= reader.since()).toList();
            if (mine.isEmpty()) continue;
            Set<Long> had = readers.findSent(reader.userId());
            var unsent = mine.stream().filter(s -> !had.contains(s.id())).toList();
            sent += alert(reader, user.get(), unsent, now) + digest(reader, user.get(), now);
        }
        return sent;
    }

    // ------------------------------------------------------------------ báo ngay

    private int alert(Reader reader, AppUser user, List<Story> unsent, Instant now) {
        LocalDateTime local = LocalDateTime.ofInstant(now, user.zone());
        if (user.isQuiet(local.toLocalTime()) && !reader.atNight()) return 0;
        long fresh = now.minus(AiNewsConstants.STILL_FRESH).getEpochSecond();
        var muted = readers.findMuted(reader.userId(), AiNewsConstants.LESS_TO_MUTE);
        int room = room(reader, local, now);
        List<Pick> picks = new ArrayList<>();
        for (Story story : unsent.stream().filter(s -> s.firstAt() >= fresh).sorted(IMPORTANT).toList()) {
            if (picks.size() == AiNewsConstants.DIGEST_LINES) break;
            if (story.tag() == NewsTag.INCIDENT && !reader.incidents()) continue;
            if (NewsWords.follows(reader.words(), story)) picks.add(new Pick(story, AiNewsConstants.WORD));
            else if (room > 0 && worth(reader, story, muted)) {
                picks.add(new Pick(story, AiNewsConstants.NOW));
                room--;
            }
        }
        return picks.isEmpty() ? 0 : send(reader.userId(), picks, user.zone(), now);
    }

    private static boolean worth(Reader reader, Story story, Set<NewsTag> muted) {
        if (!story.push() || muted.contains(story.tag())) return false;
        return story.score() >= AiNewsConstants.BIG || reader.everything() && story.tag() != NewsTag.GUIDE && story.score() > 0;
    }

    /** Hôm nay và giờ này còn được báo ngay mấy tin nữa. */
    private int room(Reader reader, LocalDateTime local, Instant now) {
        long today = now.getEpochSecond() - Duration.between(local.toLocalDate().atStartOfDay(), local).toSeconds();
        int perDay = reader.everything() ? AiNewsConstants.MAX_EVERYTHING_PER_DAY : AiNewsConstants.MAX_NOW_PER_DAY;
        int perHour = reader.everything() ? AiNewsConstants.MAX_EVERYTHING_PER_HOUR : AiNewsConstants.MAX_NOW_PER_HOUR;
        return Math.min(perDay - readers.countSent(reader.userId(), AiNewsConstants.NOW, today),
                perHour - readers.countSent(reader.userId(), AiNewsConstants.NOW, now.minus(Duration.ofHours(1)).getEpochSecond()));
    }

    /** Giành quyền trước khi gửi, để khởi động lại giữa chừng không gửi hai lần. Gửi hỏng thì trả lại để lần sau gửi. */
    private int send(long userId, List<Pick> picks, ZoneId zone, Instant now) {
        var claimed = tx.execute(s -> picks.stream().filter(p -> readers.claim(userId, p.story().id(), p.way(), now.getEpochSecond()))
                .map(Pick::story).toList());
        if (claimed == null || claimed.isEmpty()) return 0;
        OutgoingMessage message = claimed.size() == 1 ? one(claimed.getFirst(), zone)
                : OutgoingMessage.of(AiNewsMessages.MANY.formatted(claimed.size()) + lines(claimed));
        boolean ok = notifications.send(userId, message);
        ok |= push.notify(userId, AiNewsMessages.PUSH_TITLE, String.join("\n", claimed.stream().map(s -> s.lead().title()).toList())) > 0;
        if (ok) return 1;
        tx.executeWithoutResult(s -> claimed.forEach(story -> readers.release(userId, story.id())));
        paused.put(userId, now.plus(PAUSE));
        return 0;
    }

    @Override
    public OutgoingMessage one(Story story, ZoneId zone) {
        var lead = story.lead();
        LocalDateTime at = LocalDateTime.ofInstant(Instant.ofEpochSecond(lead.publishedAt()), zone);
        String text = AiNewsMessages.ONE.formatted(lead.source().shown(), lead.title(),
                story.summary() == null ? "" : AiNewsMessages.SUMMARY_LINE.formatted(story.summary()),
                VnFormat.when(at, time.nowIn(zone).toLocalDate()),
                story.sources() > 1 ? AiNewsMessages.MORE_SOURCES.formatted(story.sources()) : "", lead.link());
        return new OutgoingMessage(text, List.of(List.of(new Button(AiNewsMessages.LESS_BUTTON, BUTTON + AiNewsConstants.LESS + ":" + story.id()),
                new Button(AiNewsMessages.SAVE_BUTTON, BUTTON + AiNewsConstants.SAVE + ":" + story.id()))));
    }

    private static String lines(List<Story> stories) {
        var out = new StringBuilder();
        for (Story s : stories) {
            String shown = s.summary() == null ? s.lead().title() : s.summary();
            out.append(AiNewsMessages.LINE.formatted(s.lead().source().shown(), shown, s.lead().link()));
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ bản gom

    private int digest(Reader reader, AppUser user, Instant now) {
        LocalDateTime local = LocalDateTime.ofInstant(now, user.zone());
        for (int hour : AiNewsConstants.DIGEST_HOURS) {
            LocalDateTime due = local.toLocalDate().atTime(hour, 0);
            if (local.isBefore(due) || local.isAfter(due.plusMinutes(AiNewsConstants.DIGEST_WINDOW_MINUTES))) continue;
            String slot = local.toLocalDate() + "/" + hour;
            if (slot.equals(reader.digestSlot())) return 0;
            Set<Long> had = readers.findSent(reader.userId());
            var stories = news.findStories(Math.max(reader.since(), now.minus(AiNewsConstants.DIGEST_LOOK_BACK).getEpochSecond())).stream()
                    .filter(s -> !had.contains(s.id()) && listed(s)).sorted(IMPORTANT).limit(AiNewsConstants.DIGEST_LINES).toList();
            boolean mine = Boolean.TRUE.equals(tx.execute(s -> {
                if (!readers.claimDigest(reader.userId(), slot)) return false;
                stories.forEach(story -> readers.claim(reader.userId(), story.id(), AiNewsConstants.DIGEST, now.getEpochSecond()));
                return true;
            }));
            return mine && !stories.isEmpty() && notifications.send(reader.userId(), OutgoingMessage.of(AiNewsMessages.DIGEST + lines(stories))) ? 1 : 0;
        }
        return 0;
    }

    private static boolean listed(Story story) {
        return story.tag() != NewsTag.INCIDENT && story.tag() != NewsTag.GUIDE && story.score() > 0;
    }

    @Override
    public String today() {
        var stories = news.findStories(time.now().minus(AiNewsConstants.DIGEST_LOOK_BACK).getEpochSecond()).stream()
                .filter(NewsDeliveryImpl::listed).sorted(IMPORTANT).limit(AiNewsConstants.DIGEST_LINES).toList();
        return stories.isEmpty() ? null : AiNewsMessages.TODAY + lines(stories);
    }
}
