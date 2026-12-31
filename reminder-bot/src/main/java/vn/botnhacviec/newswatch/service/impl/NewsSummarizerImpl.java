package vn.botnhacviec.newswatch.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.VietnameseText;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsSummarizer;
import vn.botnhacviec.newswatch.utils.LeadArticle;
import vn.botnhacviec.newswatch.utils.NewsPicker;
import vn.botnhacviec.newswatch.utils.VietnameseReply;
import vn.botnhacviec.note.client.ClaudeClient;
import vn.botnhacviec.note.dto.AiTask;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Chỉ chạy khi chủ bot bật cả AI_ENABLED lẫn NEWS_SUMMARY và có người đang đọc tin. AI không có công cụ nào để dùng,
 * và chỉ nhận tiêu đề với đoạn giới thiệu của bài báo, không có gì của người dùng.
 */
@Service
public class NewsSummarizerImpl implements NewsSummarizer {

    private static final Logger log = LoggerFactory.getLogger(NewsSummarizerImpl.class);

    private final NewsRepository news;
    private final NewsReaderRepository readers;
    private final ObjectProvider<ClaudeClient> claude;
    private final TimeProvider time;
    private final boolean enabled;
    private final int monthlyLimit;
    private final String model;
    /** AI vừa hỏng thì nghỉ tới lúc này, kẻo mỗi vòng quét lại đợi hết giờ. */
    private volatile Instant restUntil = Instant.EPOCH;

    public NewsSummarizerImpl(NewsRepository news, NewsReaderRepository readers, ObjectProvider<ClaudeClient> claude, TimeProvider time,
            @Value("${app.news-watch.summary:false}") boolean enabled, @Value("${app.news-watch.monthly-limit:1000}") int monthlyLimit,
            @Value("${app.news-watch.model:claude-haiku-5-5}") String model) {
        this.news = news;
        this.readers = readers;
        this.claude = claude;
        this.time = time;
        this.enabled = enabled;
        this.monthlyLimit = monthlyLimit;
        this.model = model;
    }

    @Override
    public void translateNew() {
        Instant now = time.now();
        if (!enabled || now.isBefore(restUntil) || readers.findEnabled().isEmpty()) return;
        var client = claude.getIfAvailable();
        if (client == null || !client.available()) return;
        long month = now.atZone(ZoneOffset.UTC).toLocalDate().withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        long left = Math.min(monthlyLimit - news.countSummarised(month), NewsWatchConstants.MAX_TRANSLATED_PER_ROUND);
        if (left <= 0) return;
        List<Story> waiting = news.findUnsummarised(now.minus(NewsWatchConstants.TODAY).getEpochSecond(), 1).stream()
                .flatMap(id -> news.findStory(id).stream()).filter(story -> worthIt(story, now)).sorted(NewsPicker.IMPORTANT).limit(left).toList();
        // Vài tin một lúc: tin lớn phải gửi ngay trong vòng quét này, không đợi lần lượt từng tin
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            waiting.forEach(story -> pool.submit(() -> translate(client, story)));
        }
    }

    /** Tin thường đợi một chút xem có báo Việt nào đưa không; tin lớn thì dịch ngay để còn báo. */
    private static boolean worthIt(Story story, Instant now) {
        return NewsPicker.listed(story) && !story.inVietnamese()
                && (story.bigAt() != null || story.firstAt() <= now.minus(NewsWatchConstants.WAIT_FOR_VIETNAMESE).getEpochSecond());
    }

    private void translate(ClaudeClient client, Story story) {
        var lead = LeadArticle.of(story);
        String about = news.findExcerpt(story.topic(), lead.link());
        try {
            String question = NewsWatchMessages.QUESTION.formatted(plain(lead.title()), plain(about));
            var written = client.ask(new AiTask(model, NewsWatchMessages.PROMPT, question))
                    .flatMap(answer -> VietnameseReply.read(answer, lead.title() + " " + about)).orElse(VietnameseText.NONE);
            news.saveVietnamese(story.id(), written.title(), written.summary());
        } catch (RuntimeException e) {
            // Mất mạng hay hết giờ thì chưa tính là đã hỏi, lần sau còn thử lại
            log.warn("Dịch tin lỗi: {}", e.getClass().getSimpleName());
            restUntil = time.now().plus(NewsWatchConstants.AI_REST);
        }
    }

    /** Không cho nội dung bài tự đóng thẻ để giả làm chỉ dẫn. */
    private static String plain(String text) {
        return text.replace('<', ' ').replace('>', ' ');
    }
}
