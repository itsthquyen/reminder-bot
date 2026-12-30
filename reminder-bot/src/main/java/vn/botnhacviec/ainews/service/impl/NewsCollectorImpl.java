package vn.botnhacviec.ainews.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.AiNewsMessages;
import vn.botnhacviec.ainews.constants.NewsFormat;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.FetchedPage;
import vn.botnhacviec.ainews.dto.NewsItem;
import vn.botnhacviec.ainews.dto.Score;
import vn.botnhacviec.ainews.dto.SourceState;
import vn.botnhacviec.ainews.dto.Story;
import vn.botnhacviec.ainews.dto.StoryArticle;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.ainews.service.NewsCollector;
import vn.botnhacviec.ainews.service.NewsFetcher;
import vn.botnhacviec.ainews.utils.NewsReader;
import vn.botnhacviec.ainews.utils.NewsScorer;
import vn.botnhacviec.ainews.utils.StoryMatcher;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TimeUnits;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class NewsCollectorImpl implements NewsCollector {

    private static final Logger log = LoggerFactory.getLogger(NewsCollectorImpl.class);

    private final AiNewsRepository repository;
    private final NewsFetcher fetcher;
    private final TimeProvider time;
    private final TransactionTemplate tx;

    public NewsCollectorImpl(AiNewsRepository repository, NewsFetcher fetcher, TimeProvider time, TransactionTemplate tx) {
        this.repository = repository;
        this.fetcher = fetcher;
        this.time = time;
        this.tx = tx;
    }

    @Override
    public int collect() {
        long now = time.now().getEpochSecond();
        Map<String, SourceState> states = repository.findStates();
        var due = Arrays.stream(NewsSource.values()).filter(s -> !states.containsKey(s.name()) || states.get(s.name()).nextAt() <= now).toList();
        if (due.isEmpty()) return 0;
        var pages = download(due, states);
        int fresh = 0;
        for (NewsSource source : due) {
            try {
                fresh += take(source, states.get(source.name()), pages.get(source), now);
            } catch (RuntimeException e) {
                log.error("Xử lý nguồn tin {} lỗi", source, e);
            }
        }
        repository.deleteBefore(now - AiNewsConstants.KEEP.toSeconds());
        return fresh;
    }

    /** Tải song song. Nguồn nào treo quá lâu thì coi như hỏng, không giữ các nguồn khác lại. */
    private Map<NewsSource, FetchedPage> download(List<NewsSource> due, Map<String, SourceState> states) {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks = due.stream().map(s -> (Callable<FetchedPage>) () -> {
                var state = states.get(s.name());
                return state == null ? fetcher.fetch(s.url(), null, null) : fetcher.fetch(s.url(), state.etag(), state.lastModified());
            }).toList();
            List<Future<FetchedPage>> results = pool.invokeAll(tasks, 2 * AiNewsConstants.TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            return due.stream().collect(Collectors.toMap(s -> s, s -> result(results.get(due.indexOf(s)))));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return due.stream().collect(Collectors.toMap(s -> s, s -> FetchedPage.FAILED));
        }
    }

    private static FetchedPage result(Future<FetchedPage> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return FetchedPage.FAILED;
        } catch (ExecutionException | CancellationException e) {
            return FetchedPage.FAILED;
        }
    }

    private int take(NewsSource source, SourceState old, FetchedPage page, long now) {
        List<NewsItem> items = page.ok() && !page.unchanged() ? read(source, page) : List.of();
        if (!page.ok() || items == null) {
            failed(source, old, now);
            return 0;
        }
        var seen = repository.findSeen(items.stream().map(NewsItem::link).toList());
        var unseen = items.stream().filter(i -> !seen.contains(i.link())).toList();
        // Lần đầu gặp nguồn này: ghi nhớ hết, không gửi dồn bài cũ
        if (old == null || old.okAt() == 0) {
            tx.executeWithoutResult(s -> {
                unseen.forEach(i -> repository.remember(source, i, now));
                succeeded(source, old, page, true, true, now);
            });
            return 0;
        }
        var complete = unseen.stream().filter(i -> i.title() != null || old(i, now)).toList();
        var bare = unseen.stream().filter(i -> i.title() == null && !old(i, now)).sorted(NEWEST).toList();
        var titled = new ArrayList<>(complete);
        bare.stream().limit(AiNewsConstants.MAX_TITLE_PAGES).map(this::titled).filter(Objects::nonNull).forEach(titled::add);
        // Còn bài chưa lấy được tiêu đề thì lần sau phải đọc lại cả trang, dù trang báo không đổi
        boolean whole = titled.size() == unseen.size();
        tx.executeWithoutResult(s -> {
            titled.stream().sorted(NEWEST.reversed()).forEach(i -> file(source, i, now));
            succeeded(source, old, page, whole, !titled.isEmpty(), now);
        });
        return titled.size();
    }

    private static final Comparator<NewsItem> NEWEST = Comparator.comparing((NewsItem i) -> i.at() == null ? Instant.EPOCH : i.at()).reversed();

    /** Null khi trang không đúng dạng nữa. RSS trống là bình thường, sơ đồ trang trống thì không. */
    private static List<NewsItem> read(NewsSource source, FetchedPage page) {
        try {
            var items = NewsReader.read(source, page.body());
            return items.isEmpty() && source.format() != NewsFormat.FEED ? null : items;
        } catch (Exception e) {
            log.warn("Nguồn tin {} không đúng dạng: {}", source, e.getClass().getSimpleName());
            return null;
        }
    }

    private NewsItem titled(NewsItem bare) {
        var page = fetcher.fetch(bare.link(), null, null);
        return page.ok() ? NewsReader.page(bare, page.body()) : null;
    }

    private static boolean old(NewsItem item, long now) {
        return item.at() != null && item.at().getEpochSecond() < now - AiNewsConstants.OLD_NEWS.toSeconds();
    }

    private void file(NewsSource source, NewsItem item, long now) {
        if (old(item, now) || !NewsScorer.aboutAi(source, item.title())) {
            repository.remember(source, item, now);
            return;
        }
        Score score = NewsScorer.score(source, item);
        var same = repository.findStories(now - AiNewsConstants.SAME_STORY_WITHIN.toSeconds()).stream()
                .filter(s -> (s.tag() == NewsTag.INCIDENT) == (score.tag() == NewsTag.INCIDENT))
                .filter(s -> s.articles().stream().anyMatch(a -> StoryMatcher.same(a.title(), item.title()))).findFirst();
        if (same.isEmpty() || score.tag() == NewsTag.INCIDENT) {
            repository.addArticle(repository.addStory(score.tag(), score.points(), score.reasons(), source.push(), now), source, item, now);
            return;
        }
        long id = same.get().id();
        repository.addArticle(id, source, item, now);
        repository.findStory(id).ifPresent(s -> repository.updateStory(id, together(s, now), s.push() || source.push(), now));
    }

    /** Điểm của cả chuyện: bài cao điểm nhất, cộng thêm khi nhiều nguồn cùng đưa trong ít giờ. */
    static Score together(Story story, long now) {
        Score best = story.articles().stream().map(a -> NewsScorer.score(a.source(), new NewsItem(a.link(), a.title(), a.excerpt(), null)))
                .max(Comparator.comparingInt(Score::points)).orElseThrow();
        long sources = story.articles().stream().filter(a -> a.seenAt() >= now - AiNewsConstants.SPREAD_WITHIN.toSeconds())
                .map(StoryArticle::source).distinct().count();
        if (sources < AiNewsConstants.SPREAD_SOURCES) return best;
        return new Score(best.points() + AiNewsConstants.SPREAD_POINTS, best.tag(),
                (best.reasons().isEmpty() ? "" : best.reasons() + ", ") + AiNewsMessages.WHY_SPREAD.formatted(sources));
    }

    private void succeeded(NewsSource source, SourceState old, FetchedPage page, boolean whole, boolean fresh, long now) {
        repository.saveState(new SourceState(source.name(), whole ? page.etag() : null, whole ? page.lastModified() : null,
                now + source.minutes() * TimeUnits.SECONDS_PER_MINUTE, 0, now, fresh || old == null ? now : old.freshAt(),
                old != null && old.warned() && old.failures() == 0 && !fresh));
    }

    private void failed(NewsSource source, SourceState old, long now) {
        int failures = old == null ? 1 : old.failures() + 1;
        long minutes = Math.min((long) source.minutes() << Math.min(failures, 10), AiNewsConstants.MAX_BACKOFF_MINUTES);
        repository.saveState(new SourceState(source.name(), old == null ? null : old.etag(), old == null ? null : old.lastModified(),
                now + minutes * TimeUnits.SECONDS_PER_MINUTE, failures, old == null ? 0 : old.okAt(), old == null ? now : old.freshAt(),
                old != null && old.warned()));
    }
}
