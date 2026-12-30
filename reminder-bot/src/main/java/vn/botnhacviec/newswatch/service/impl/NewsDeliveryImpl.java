package vn.botnhacviec.newswatch.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.NoticeSent;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.newswatch.constants.DigestTime;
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
import vn.botnhacviec.newswatch.service.NewsFetcher;
import vn.botnhacviec.newswatch.utils.LeadArticle;
import vn.botnhacviec.newswatch.utils.NewsPicker;
import vn.botnhacviec.newswatch.utils.NewsReader;
import vn.botnhacviec.newswatch.utils.NewsView;
import vn.botnhacviec.newswatch.utils.NewsWords;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.webpush.service.WebPushService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private final ApplicationEventPublisher events;
    private final Map<Long, Instant> paused = new ConcurrentHashMap<>();

    public NewsDeliveryImpl(NewsRepository news, NewsReaderRepository readers, AppUserRepository users, UserNotificationService notifications,
            WebPushService push, NewsFetcher fetcher, TimeProvider time, TransactionTemplate tx, ApplicationEventPublisher events) {
        this.news = news;
        this.readers = readers;
        this.users = users;
        this.notifications = notifications;
        this.push = push;
        this.fetcher = fetcher;
        this.time = time;
        this.tx = tx;
        this.events = events;
    }

    /** Một chuyện sắp gửi và cách gửi: vì là tin lớn, hay vì có từ khóa. */
    private record Pick(Story story, String way) {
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
            Set<Long> had = readers.findSent(userId);
            for (Reader reader : one.getValue()) sent += alert(reader, user.get(), recent, had, now);
            sent += digest(one.getValue(), user.get(), recent, now);
        }
        return sent;
    }

    private static List<Story> unsent(Reader reader, List<Story> stories, Set<Long> had) {
        return stories.stream().filter(s -> s.topic() == reader.topic() && s.firstAt() >= reader.since() && !had.contains(s.id())).toList();
    }

    // ------------------------------------------------------------------ báo ngay

    private int alert(Reader reader, AppUser user, List<Story> recent, Set<Long> had, Instant now) {
        LocalDateTime local = LocalDateTime.ofInstant(now, user.zone());
        if (user.isQuiet(local.toLocalTime()) && !reader.atNight()) return 0;
        long fresh = now.minus(NewsWatchConstants.STILL_FRESH).getEpochSecond();
        var muted = readers.findMuted(reader.userId(), reader.topic(), NewsWatchConstants.LESS_TO_MUTE);
        int room = room(reader, NewsWatchConstants.NOW, local, now), wordRoom = room(reader, NewsWatchConstants.WORD, local, now);
        List<Story> alerted = new ArrayList<>(alerted(reader.userId(), recent, now));
        var words = new NewsWords(reader.words());
        List<Pick> picks = new ArrayList<>();
        for (Story story : unsent(reader, recent, had).stream().filter(s -> newest(s) >= fresh).sorted(NewsPicker.IMPORTANT).toList()) {
            if (story.tag() == NewsTag.INCIDENT && !reader.incidents()) continue;
            if (wordRoom > 0 && words.follow(story)) {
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

    private static long newest(Story story) {
        return story.articles().stream().mapToLong(a -> Math.min(a.publishedAt(), a.seenAt())).max().orElse(0);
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
        var claimed = tx.execute(s -> picks.stream().filter(p -> readers.claim(userId, p.story().id(), p.way(), now.getEpochSecond()))
                .map(Pick::story).toList());
        if (claimed == null || claimed.isEmpty()) return 0;
        Story first = claimed.getFirst();
        boolean ok = notifications.send(userId, claimed.size() == 1 ? one(first, LeadArticle.of(first), zone) : NewsView.many(reader.topic(), claimed));
        ok |= push.notify(userId, NewsWatchMessages.PUSH_TITLE.formatted(reader.topic().shown()),
                String.join("\n", claimed.stream().map(s -> LeadArticle.of(s).title()).toList())) > 0;
        if (ok) return 1;
        giveBack(userId, claimed, now);
        return 0;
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

    // ------------------------------------------------------------------ bản gom

    /** Một tin nhắn cho mọi chủ đề đang bật, gửi sau giờ yên lặng nếu còn trong khung giờ của bản gom. */
    private int digest(List<Reader> mine, AppUser user, List<Story> recent, Instant now) {
        LocalDateTime local = LocalDateTime.ofInstant(now, user.zone());
        if (user.isQuiet(local.toLocalTime())) return 0;
        for (DigestTime digest : DigestTime.values()) {
            LocalDateTime due = local.toLocalDate().atTime(digest.hour(), 0);
            if (local.isBefore(due) || local.isAfter(due.plusMinutes(NewsWatchConstants.DIGEST_WINDOW_MINUTES))) continue;
            String slot = local.toLocalDate() + "/" + digest.hour();
            var waiting = mine.stream().filter(r -> !slot.equals(r.digestSlot())).toList();
            return waiting.isEmpty() ? 0 : gather(waiting, slot, digest.title().formatted(VnFormat.dayMonth(local.toLocalDate())), recent, now);
        }
        return 0;
    }

    private int gather(List<Reader> waiting, String slot, String title, List<Story> recent, Instant now) {
        long userId = waiting.getFirst().userId(), from = now.minus(NewsWatchConstants.DIGEST_LOOK_BACK).getEpochSecond();
        var choice = choose(userId, waiting, recent.stream().filter(s -> newest(s) >= from).toList());
        boolean mine = Boolean.TRUE.equals(tx.execute(s -> {
            if (!readers.claimDigest(userId, slot)) return false;
            claim(userId, choice.stories(), now);
            return true;
        }));
        if (!mine || choice.stories().isEmpty()) return 0;
        if (notifications.send(userId, NewsView.digest(title, choice.chosen(), choice.more()))) {
            events.publishEvent(new NoticeSent(userId, NoticeTopic.NEWS, LocalDate.parse(slot.substring(0, slot.indexOf('/')))));
            return 1;
        }
        giveBack(userId, choice.stories(), now);
        readers.releaseDigest(userId);
        return 0;
    }

    /** more là sau lần này vẫn còn tin chưa gửi. */
    private record Choice(Map<NewsTopic, List<Story>> chosen, boolean more) {
        List<Story> stories() {
            return chosen.values().stream().flatMap(List::stream).toList();
        }
    }

    private Choice choose(long userId, List<Reader> mine, List<Story> stories) {
        Set<Long> had = readers.findSent(userId);
        Map<NewsTopic, List<Story>> chosen = new EnumMap<>(NewsTopic.class);
        long waiting = 0;
        for (Reader reader : mine) {
            var unsent = unsent(reader, stories, had).stream().filter(NewsPicker::listed).toList();
            var picked = NewsPicker.pick(unsent);
            waiting += unsent.size() - picked.size();
            if (!picked.isEmpty()) chosen.put(reader.topic(), picked);
        }
        return new Choice(chosen, waiting > 0);
    }

    private void claim(long userId, List<Story> stories, Instant now) {
        stories.forEach(story -> readers.claim(userId, story.id(), NewsWatchConstants.DIGEST, now.getEpochSecond()));
    }

    // ------------------------------------------------------------------ khi được hỏi

    @Override
    public Optional<OutgoingMessage> today(long userId, Set<NewsTopic> topics) {
        var stories = news.findStories(time.now().minus(NewsWatchConstants.TODAY).getEpochSecond());
        Map<NewsTopic, List<Story>> chosen = new EnumMap<>(NewsTopic.class);
        for (NewsTopic topic : topics) {
            var picked = NewsPicker.pick(stories.stream().filter(s -> s.topic() == topic).toList());
            if (!picked.isEmpty()) chosen.put(topic, picked);
        }
        if (chosen.isEmpty()) return Optional.empty();
        // Tin vừa xem ở đây thì bản gom sau và nút Xem thêm không nhắc lại
        Instant now = time.now();
        tx.executeWithoutResult(s -> claim(userId, chosen.values().stream().flatMap(List::stream).toList(), now));
        boolean more = !choose(userId, enabled(userId, topics), stories).stories().isEmpty();
        return Optional.of(NewsView.digest(NewsWatchMessages.TODAY, chosen, more));
    }

    @Override
    public Optional<OutgoingMessage> more(long userId, Set<NewsTopic> topics) {
        Instant now = time.now();
        var choice = choose(userId, enabled(userId, topics), news.findStories(now.minus(NewsWatchConstants.TODAY).getEpochSecond()));
        if (choice.stories().isEmpty()) return Optional.empty();
        tx.executeWithoutResult(s -> claim(userId, choice.stories(), now));
        return Optional.of(NewsView.digest(NewsWatchMessages.MORE, choice.chosen(), choice.more()));
    }

    private List<Reader> enabled(long userId, Set<NewsTopic> topics) {
        return readers.find(userId).stream().filter(r -> r.enabled() && topics.contains(r.topic())).toList();
    }
}
