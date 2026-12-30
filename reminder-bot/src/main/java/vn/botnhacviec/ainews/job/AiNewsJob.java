package vn.botnhacviec.ainews.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.botnhacviec.ainews.repository.NewsReaderRepository;
import vn.botnhacviec.ainews.service.NewsCollector;
import vn.botnhacviec.ainews.service.NewsDelivery;
import vn.botnhacviec.ainews.service.NewsSummarizer;
import vn.botnhacviec.ainews.service.SourceWatchService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureJob;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Mỗi vòng quét: hỏi nguồn tới lượt, tóm tắt, gửi. Chạy ở luồng riêng để tải trang chậm không làm trễ lời nhắc. */
@Component
public class AiNewsJob implements FeatureJob {

    private static final Logger log = LoggerFactory.getLogger(AiNewsJob.class);

    private final NewsReaderRepository readers;
    private final NewsCollector collector;
    private final NewsSummarizer summarizer;
    private final NewsDelivery delivery;
    private final SourceWatchService watch;
    private final boolean enabled;
    private final AtomicBoolean running = new AtomicBoolean();

    public AiNewsJob(NewsReaderRepository readers, NewsCollector collector, NewsSummarizer summarizer, NewsDelivery delivery, SourceWatchService watch,
            @Value("${app.ai-news.enabled:true}") boolean enabled, @Value("${app.features.disabled:}") Set<String> disabled) {
        this.readers = readers;
        this.collector = collector;
        this.summarizer = summarizer;
        this.delivery = delivery;
        this.watch = watch;
        this.enabled = enabled && !disabled.contains(FeatureKind.AI_NEWS.key());
    }

    @Override
    public void runDue() {
        if (!enabled || !running.compareAndSet(false, true)) return;
        Thread.ofVirtual().name("ai-news").start(() -> {
            try {
                round();
            } catch (RuntimeException e) {
                log.error("Vòng quét tin AI lỗi", e);
            } finally {
                running.set(false);
            }
        });
    }

    /** Chưa ai bật thì không gọi trang nào. */
    public void round() {
        if (readers.findEnabled().isEmpty()) return;
        collector.collect();
        summarizer.summarizeNew();
        delivery.deliver();
        watch.warnOwner();
    }
}
