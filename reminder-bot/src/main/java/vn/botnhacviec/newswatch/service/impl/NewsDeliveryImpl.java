package vn.botnhacviec.newswatch.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.newswatch.constants.NewsFormat;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.dto.NewsItem;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsDelivery;
import vn.botnhacviec.newswatch.service.NewsDigestService;
import vn.botnhacviec.newswatch.service.NewsFetcher;
import vn.botnhacviec.newswatch.utils.LeadArticle;
import vn.botnhacviec.newswatch.utils.NewsPicker;
import vn.botnhacviec.newswatch.utils.NewsReader;
import vn.botnhacviec.newswatch.utils.NewsView;
import vn.botnhacviec.newswatch.utils.NewsWords;
import vn.botnhacviec.newswatch.utils.NightRest;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.webpush.service.WebPushService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class NewsDeliveryImpl implements NewsDelivery {

    /** Gửi không được thì nghỉ bấy lâu rồi mới thử lại người đó. */
    private static final Duration PAUSE = Duration.ofMinutes(10);

    private final NewsRepository news;
    private final NewsReaderRepository readers;
    private final AppUserRepository users;
    private final UserNotificationService notifications;
    private final WebPushService push;
    private final NewsFetcher fetcher;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final NewsDigestService digests;
    private final Map<Long, Instant> paused = new ConcurrentHashMap<>();

    public NewsDeliveryImpl(NewsRepository news, NewsReaderRepository readers, AppUserRepository users, UserNotificationService notifications,
            WebPushService push, NewsFetcher fetcher, TimeProvider time, TransactionTemplate tx, NewsDigestService digests) {
        this.news = news;
        this.readers = readers;
        this.users = users;
        this.notifications = notifications;
        this.push = push;
        this.fetcher = fetcher;
        this.time = time;
        this.tx = tx;
        this.digests = digests;
    }

    /** Một chuyện sắp gửi và cách gửi: vì là tin lớn, hay vì có từ khóa. */
    private record Pick(Story story, String way) {
    }

    /**
     * Những gì cần biết về một người trước khi gửi.
     *
     * @param had      mọi chuyện đã gửi
     * @param digested trong đó, những chuyện mới chỉ nằm trong bản gom và lúc gửi bản đó
     */
    private record Inbox(AppUser user, List<Story> recent, Set<Long> had, Map<Long, Long> digested) {

        /** Tin đêm thường chỉ là một dòng trong bản gom sáng, tới trưa mới có thêm nhiều báo đưa. Lúc đó vẫn phải báo. */
        boolean open(Story story) {
            Long at = digested.get(story.id());
            return !had.contains(story.id()) || at != null && story.bigAt() != null && story.bigAt() > at;
        }
    }

    @Override
    public int deliver() {
        var enabled = readers.findEnabled().stream().collect(Collectors.groupingBy(Reader::userId, LinkedHashMap::new, Collectors.toList()));
        if (enabled.isEmpty()) return 0;
        Instant now = time.now();
        var recent = news.findStories(now.minus(NewsWatchConstants.TODAY).getEpochSecond());
        int sent = 0;
        for (var one : enabled.entrySet()) {
            long userId = one.getKey();
            if (paused.getOrDefault(userId, Instant.EPOCH).isAfter(now)) continue;
            var user = users.findById(userId);
            if (user.isEmpty()) continue;
            var inbox = new Inbox(user.get(), recent, readers.findSent(userId), readers.findDigested(userId));
            for (Reader reader : one.getValue()) sent += alert(reader, inbox, now);
            var outcome = digests.send(user.get(), one.getValue(), recent, now);
            if (outcome == NewsDigestService.Outcome.SENT) sent++;
            else if (outcome == NewsDigestService.Outcome.FAILED) paused.put(userId, now.plus(PAUSE));
        }
        return sent;
    }

    /** Chuyện có từ lúc bật, hoặc có trước đó nhưng giờ mới thành tin lớn. Tin cũ hơn chỉ nằm trong bản gom, không báo dồn. */
    private static boolean sinceTurnedOn(Reader reader, Story story) {
        return story.firstAt() >= reader.since() || story.bigAt() != null && story.bigAt() >= reader.since();
    }

    // ------------------------------------------------------------------ báo ngay

    private int alert(Reader reader, Inbox inbox, Instant now) {
        AppUser user = inbox.user();
        LocalDateTime local = LocalDateTime.ofInstant(now, user.zone());
        if (NightRest.resting(user, local.toLocalTime()) && !reader.atNight()) return 0;
        long fresh = now.minus(NewsWatchConstants.STILL_FRESH).getEpochSecond();
        var muted = readers.findMuted(reader.userId(), reader.topic(), NewsWatchConstants.LESS_TO_MUTE);
        int room = room(reader, NewsWatchConstants.NOW, local, now), wordRoom = room(reader, NewsWatchConstants.WORD, local, now);
        List<Story> alerted = new ArrayList<>(alerted(reader.userId(), inbox.recent(), now));
        var words = new NewsWords(reader.words());
        List<Pick> picks = new ArrayList<>();
        var candidates = inbox.recent().stream().filter(s -> s.topic() == reader.topic() && inbox.open(s) && sinceTurnedOn(reader, s))
                .filter(s -> NewsPicker.newest(s) >= fresh);
        for (Story story : candidates.sorted(NewsPicker.IMPORTANT).toList()) {
            if (story.tag() == NewsTag.INCIDENT && !reader.incidents()) continue;
            if (wordRoom > 0 && !inbox.had().contains(story.id()) && words.follow(story)) {
                picks.add(new Pick(story, NewsWatchConstants.WORD));
                wordRoom--;
            } else if (room > 0 && !muted.contains(story.tag()) && worth(reader, story, alerted, now)) {
                picks.add(new Pick(story, NewsWatchConstants.NOW));
                alerted.add(story);
                room--;
            }
        }
        return picks.isEmpty() ? 0 : send(reader, picks, user.zone(), now);
    }

    /** Những chuyện vừa báo ngay cho người này, để không báo dồn mọi diễn biến của cùng một điểm nóng. */
    private List<Story> alerted(long userId, List<Story> recent, Instant now) {
        var ids = readers.findSent(userId, NewsWatchConstants.NOW, now.minus(NewsWatchConstants.SAME_PLACE_QUIET).getEpochSecond());
        return recent.stream().filter(s -> ids.contains(s.id())).toList();
    }

    private static boolean worth(Reader reader, Story story, List<Story> alerted, Instant now) {
        if (reader.everything() && story.tag() != NewsTag.CEREMONY && NewsPicker.listed(story)) return true;
        if (story.bigAt() == null || NewsPicker.moreOfTheSame(story, alerted)) return false;
        return story.topic() == NewsTopic.AI || story.inVietnamese() || story.bigAt() <= now.minus(NewsWatchConstants.WAIT_FOR_VIETNAMESE).getEpochSecond();
    }

    /** Hôm nay và giờ này còn được báo ngay mấy tin nữa theo cách này. */
    private int room(Reader reader, String way, LocalDateTime local, Instant now) {
        long today = now.getEpochSecond() - Duration.between(local.toLocalDate().atStartOfDay(), local).toSeconds();
        boolean word = way.equals(NewsWatchConstants.WORD);
        int perDay = word ? NewsWatchConstants.MAX_WORD_PER_DAY
                : reader.everything() ? NewsWatchConstants.MAX_EVERYTHING_PER_DAY : NewsWatchConstants.MAX_NOW_PER_DAY;
        int perHour = word ? NewsWatchConstants.MAX_WORD_PER_HOUR
                : reader.everything() ? NewsWatchConstants.MAX_EVERYTHING_PER_HOUR : NewsWatchConstants.MAX_NOW_PER_HOUR;
        return Math.min(perDay - readers.countSent(reader.userId(), reader.topic(), way, today),
                perHour - readers.countSent(reader.userId(), reader.topic(), way, now.minus(Duration.ofHours(1)).getEpochSecond()));
    }

    /** Giành quyền trước khi gửi, để khởi động lại giữa chừng không gửi hai lần. Gửi hỏng thì trả lại để lần sau gửi. */
    private int send(Reader reader, List<Pick> picks, ZoneId zone, Instant now) {
        long userId = reader.userId();
        long at = now.getEpochSecond();
        var claimed = tx.execute(s -> picks.stream().filter(p -> claim(userId, p, at)).map(Pick::story).toList());
        if (claimed == null || claimed.isEmpty()) return 0;
        Story first = claimed.getFirst();
        boolean ok = notifications.send(userId, claimed.size() == 1 ? one(first, LeadArticle.of(first), zone) : NewsView.many(reader.topic(), claimed));
        ok |= push.notify(userId, NewsWatchMessages.PUSH_TITLE.formatted(reader.topic().shown()),
                String.join("\n", claimed.stream().map(s -> LeadArticle.of(s).title()).toList())) > 0;
        if (ok) return 1;
        giveBack(userId, claimed, now);
        return 0;
    }

    private boolean claim(long userId, Pick pick, long at) {
        return readers.claim(userId, pick.story().id(), pick.way(), at) || readers.raise(userId, pick.story().id(), at);
    }

    private void giveBack(long userId, List<Story> claimed, Instant now) {
        tx.executeWithoutResult(s -> claimed.forEach(story -> readers.release(userId, story.id())));
        paused.put(userId, now.plus(PAUSE));
    }

    @Override
    public OutgoingMessage one(Story story, StoryArticle lead, ZoneId zone) {
        return NewsView.one(story, lead, excerpt(story.topic(), lead), LocalDateTime.ofInstant(Instant.ofEpochSecond(lead.publishedAt()), zone),
                time.nowIn(zone).toLocalDate());
    }

    /** Nguồn không kèm đoạn giới thiệu thì lấy ở chính trang bài, mỗi bài một lần. */
    private String excerpt(NewsTopic topic, StoryArticle lead) {
        String known = news.findExcerpt(topic, lead.link());
        if (!known.isEmpty() || lead.source().format() != NewsFormat.NEWS_SITEMAP) return known;
        var page = fetcher.fetch(lead.link(), null, null);
        var read = page.ok() ? NewsReader.page(new NewsItem(lead.link(), lead.title(), null, Instant.EPOCH), page.body()) : null;
        String about = read == null ? "" : read.excerpt();
        if (!about.isEmpty()) news.saveExcerpt(topic, lead.link(), about);
        return about;
    }
}
