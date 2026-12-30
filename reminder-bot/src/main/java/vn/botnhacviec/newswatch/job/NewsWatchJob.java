package vn.botnhacviec.newswatch.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.service.NewsCollector;
import vn.botnhacviec.newswatch.service.NewsDelivery;
import vn.botnhacviec.newswatch.service.NewsSummarizer;
import vn.botnhacviec.newswatch.service.SourceWatchService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureJob;

import java.time.Instant;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Mỗi vòng quét: hỏi nguồn tới lượt, tóm tắt, gửi. Chạy ở luồng riêng để tải trang chậm không làm trễ lời nhắc. */
@Component
public class NewsWatchJob implements FeatureJob {

    private static final Logger log = LoggerFactory.getLogger(NewsWatchJob.class);

    private final NewsReaderRepository readers;
    private final NewsCollector collector;
    private final NewsSummarizer summarizer;
    private final NewsDelivery delivery;
    private final SourceWatchService watch;
    private final boolean enabled;
    private final TimeProvider time;
    private final AtomicBoolean running = new AtomicBoolean();
    private volatile Instant deliveredAt = Instant.EPOCH;

    public NewsWatchJob(NewsReaderRepository readers, NewsCollector collector, NewsSummarizer summarizer, NewsDelivery delivery,
            SourceWatchService watch, TimeProvider time,
            @Value("${app.news-watch.enabled:true}") boolean enabled, @Value("${app.features.disabled:}") Set<String> disabled) {
        this.readers = readers;
        this.collector = collector;
        this.summarizer = summarizer;
        this.delivery = delivery;
        this.watch = watch;
        this.time = time;
        this.enabled = enabled && !disabled.contains(FeatureKind.NEWS_WATCH.key());
    }

    @Override
    public void runDue() {
        if (!enabled || !running.compareAndSet(false, true)) return;
        Thread.ofVirtual().name("news-watch").start(() -> {
            try {
                round();
            } catch (RuntimeException e) {
                log.error("Vòng quét tin nóng lỗi", e);
            } finally {
                running.set(false);
            }
        });
    }

    /** Chưa ai bật thì không gọi trang nào. */
    public void round() {
        if (readers.findEnabled().isEmpty()) return;
        int fresh = collector.collect();
        summarizer.summarizeNew();
        // Không có bài mới thì mỗi phút xem một lần là đủ cho bản gom và tin chờ hết giờ yên lặng
        Instant now = time.now();
        if (fresh > 0 || !now.isBefore(deliveredAt.plus(NewsWatchConstants.DELIVER_EVERY))) {
            delivery.deliver();
            deliveredAt = now;
        }
        watch.warnOwner();
    }
}
