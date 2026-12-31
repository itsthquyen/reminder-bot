package vn.botnhacviec.newswatch.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsFormat;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsSource.Tier;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.FetchedPage;
import vn.botnhacviec.newswatch.dto.NewsItem;
import vn.botnhacviec.newswatch.dto.SeenTitle;
import vn.botnhacviec.newswatch.dto.SourceState;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsCollector;
import vn.botnhacviec.newswatch.service.NewsFetcher;
import vn.botnhacviec.newswatch.utils.NewsReader;
import vn.botnhacviec.newswatch.utils.NewsScorer;
import vn.botnhacviec.newswatch.utils.TitleIndex;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TimeUnits;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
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

    private final NewsRepository repository;
    private final NewsFetcher fetcher;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    /** Tiêu đề gần đây của từng chủ đề, giữ sẵn để không đọc lại cơ sở dữ liệu mỗi vòng. */
    private final Map<NewsTopic, TitleIndex> indexes = new EnumMap<>(NewsTopic.class);
    private long cleanedAt;

    public NewsCollectorImpl(NewsRepository repository, NewsFetcher fetcher, TimeProvider time, TransactionTemplate tx) {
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
                // Phần đang nhớ có thể đã lệch với cơ sở dữ liệu, lần sau đọc lại
                indexes.remove(source.topic());
                log.error("Xử lý nguồn tin {} lỗi", source, e);
            }
        }
        if (now - cleanedAt >= NewsWatchConstants.CLEAN_EVERY.toSeconds()) {
            repository.deleteBefore(now - NewsWatchConstants.KEEP.toSeconds());
            cleanedAt = now;
        }
        return fresh;
    }

    /** Một lần tải. Hai chủ đề đọc chung một trang và cùng thấy trang đó lần cuối như nhau thì chỉ tải một lần. */
    private record Visit(String url, String etag, String lastModified) {
        static Visit of(NewsSource source, SourceState state) {
            return state == null ? new Visit(source.url(), null, null) : new Visit(source.url(), state.etag(), state.lastModified());
        }
    }

    /** Tải song song. Nguồn nào treo quá lâu thì coi như hỏng, không giữ các nguồn khác lại. */
    private Map<NewsSource, FetchedPage> download(List<NewsSource> due, Map<String, SourceState> states) {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var visits = due.stream().map(s -> Visit.of(s, states.get(s.name()))).distinct().toList();
            var tasks = visits.stream().map(v -> (Callable<FetchedPage>) () -> fetcher.fetch(v.url(), v.etag(), v.lastModified())).toList();
            List<Future<FetchedPage>> results = pool.invokeAll(tasks, 2 * NewsWatchConstants.TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            var pages = results.stream().map(NewsCollectorImpl::result).toList();
            return due.stream().collect(Collectors.toMap(s -> s, s -> pages.get(visits.indexOf(Visit.of(s, states.get(s.name()))))));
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
        var wanted = items.stream().filter(i -> !skipped(source, i, now)).toList();
        var seen = repository.findSeen(source.topic(), wanted.stream().map(NewsItem::link).toList());
        var unseen = wanted.stream().filter(i -> !seen.contains(i.link())).toList();
        long newest = items.stream().filter(i -> i.at() != null).mapToLong(i -> i.at().getEpochSecond()).max().orElse(0);
        if (old == null || old.okAt() == 0) return meet(source, old, page, unseen, now);
        var complete = unseen.stream().filter(i -> i.title() != null || old(i, now)).toList();
        var bare = unseen.stream().filter(i -> i.title() == null && !old(i, now)).sorted(NEWEST).toList();
        var titled = new ArrayList<>(complete);
        bare.stream().limit(NewsWatchConstants.MAX_TITLE_PAGES).map(this::titled).filter(Objects::nonNull).forEach(titled::add);
        // Còn bài chưa lấy được tiêu đề thì lần sau phải đọc lại cả trang, dù trang báo không đổi
        boolean whole = titled.size() == unseen.size();
        boolean resumed = old.failures() == 0 && now - old.okAt() > NewsWatchConstants.RESUMED_AFTER.toSeconds();
        tx.executeWithoutResult(s -> {
            for (NewsItem item : titled.stream().sorted(NEWEST.reversed()).toList())
                file(source, item, resumed && item.at() != null ? Math.min(now, item.at().getEpochSecond()) : now, now);
            succeeded(source, old, page, whole, titled.isEmpty() ? newest : now, now);
        });
        return titled.size();
    }

    /** Lần đầu gặp nguồn này: bài trong ngày tính theo giờ đăng để có ngay cái mà xem, bài cũ hơn hoặc không rõ ngày thì chỉ ghi nhớ. */
    private int meet(NewsSource source, SourceState old, FetchedPage page, List<NewsItem> items, long now) {
        long from = now - NewsWatchConstants.TODAY.toSeconds();
        var today = source.format().dated() ? items.stream().filter(i -> i.title() != null && i.at() != null && i.at().getEpochSecond() >= from)
                .sorted(NEWEST.reversed()).toList() : List.<NewsItem>of();
        tx.executeWithoutResult(s -> {
            items.stream().filter(i -> !today.contains(i)).forEach(i -> repository.remember(source, i, now));
            today.forEach(i -> file(source, i, Math.min(now, i.at().getEpochSecond()), now));
            succeeded(source, old, page, true, now, now);
        });
        return today.size();
    }

    /** Bài cũ hoặc ngoài chủ đề thì bỏ qua luôn, khỏi lưu. Nguồn không ghi ngày chắc chắn thì phải lưu, kẻo bài cũ thành bài mới. */
    private static boolean skipped(NewsSource source, NewsItem item, long now) {
        return source.format().dated() && (old(item, now) || !NewsScorer.onTopic(source, item.title()));
    }

    private static final Comparator<NewsItem> NEWEST = Comparator.comparing((NewsItem i) -> i.at() == null ? Instant.EPOCH : i.at()).reversed();

    /** Null khi trang không đúng dạng nữa. RSS trống là bình thường, sơ đồ trang và danh sách model trống thì không. */
    private static List<NewsItem> read(NewsSource source, FetchedPage page) {
        try {
            var items = NewsReader.read(source, page.body());
            boolean mayBeEmpty = source.format() == NewsFormat.FEED || source.format() == NewsFormat.NEWS_SITEMAP;
            return items.isEmpty() && !mayBeEmpty ? null : items;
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
        return item.at() != null && item.at().getEpochSecond() < now - NewsWatchConstants.OLD_NEWS.toSeconds();
    }

    /** at là lúc coi như thấy bài này, để người vừa bật lại không nhận dồn tin ra trong lúc tắt. */
    private void file(NewsSource source, NewsItem item, long at, long now) {
        if (old(item, now) || !NewsScorer.onTopic(source, item.title())) {
            repository.remember(source, item, now);
            return;
        }
        // Mỗi sự cố dịch vụ là một chuyện riêng, dù tiêu đề hay giống nhau
        boolean alone = source.tier() == Tier.STATUS;
        TitleIndex index = index(source.topic(), now);
        var known = alone ? OptionalLong.empty() : index.storyOf(item.title(), at);
        long id = known.isPresent() ? known.getAsLong() : repository.addStory(source.topic(), at);
        repository.addArticle(id, source, item, at);
        if (!alone) index.add(new SeenTitle(id, source, item.title(), at));
        var story = repository.findStory(id).orElseThrow();
        repository.updateStory(id, NewsScorer.score(story.topic(), story.articles(), event -> index.ongoing(id, event)), at);
    }

    private TitleIndex index(NewsTopic topic, long now) {
        long since = now - NewsWatchConstants.REMEMBER_TITLES.toSeconds();
        var index = indexes.computeIfAbsent(topic, t -> new TitleIndex(t, repository.findTitles(t, since).stream()
                .filter(s -> NewsScorer.onTopic(s.source(), s.title())).toList()));
        index.forgetBefore(since);
        return index;
    }

    /** newest là lúc nguồn này có bài mới nhất, 0 nếu không biết. */
    private void succeeded(NewsSource source, SourceState old, FetchedPage page, boolean whole, long newest, long now) {
        long freshAt = old == null ? now : Math.max(old.freshAt(), Math.min(newest, now));
        repository.saveState(new SourceState(source.name(), whole ? page.etag() : null, whole ? page.lastModified() : null,
                now + source.minutes() * TimeUnits.SECONDS_PER_MINUTE, 0, now, freshAt,
                old != null && old.warned() && old.failures() == 0 && freshAt == old.freshAt()));
    }

    private void failed(NewsSource source, SourceState old, long now) {
        int failures = old == null ? 1 : old.failures() + 1;
        long minutes = Math.min((long) source.minutes() << Math.min(failures, 10), NewsWatchConstants.MAX_BACKOFF_MINUTES);
        repository.saveState(new SourceState(source.name(), old == null ? null : old.etag(), old == null ? null : old.lastModified(),
                now + minutes * TimeUnits.SECONDS_PER_MINUTE, failures, old == null ? 0 : old.okAt(), old == null ? now : old.freshAt(),
                old != null && old.warned()));
    }
}
