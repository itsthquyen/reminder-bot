package vn.botnhacviec.newswatch.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.newswatch.constants.NewsSource.Tier;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.StoryArticle;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.service.NewsSummarizer;
import vn.botnhacviec.newswatch.utils.LeadArticle;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.note.client.ClaudeClient;

import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Chỉ chạy khi chủ bot bật cả AI_ENABLED lẫn NEWS_SUMMARY và có người đang đọc tin. AI không có công cụ nào để dùng.
 * Báo Việt đã có sẵn đoạn giới thiệu nên không cần tóm tắt.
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

    public NewsSummarizerImpl(NewsRepository news, NewsReaderRepository readers, ObjectProvider<ClaudeClient> claude, TimeProvider time,
            @Value("${app.news-watch.summary:false}") boolean enabled, @Value("${app.news-watch.monthly-limit:1000}") int monthlyLimit) {
        this.news = news;
        this.readers = readers;
        this.claude = claude;
        this.time = time;
        this.enabled = enabled;
        this.monthlyLimit = monthlyLimit;
    }

    @Override
    public void summarizeNew() {
        if (!enabled || readers.findEnabled().isEmpty()) return;
        var client = claude.getIfAvailable();
        if (client == null || !client.available()) return;
        var now = time.now();
        long month = now.atZone(ZoneOffset.UTC).toLocalDate().withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        long left = Math.min(monthlyLimit - news.countSummarised(month), NewsWatchConstants.MAX_SUMMARIES_PER_ROUND);
        if (left <= 0) return;
        news.findUnsummarised(now.minus(NewsWatchConstants.TODAY).getEpochSecond(), NewsWatchConstants.SUMMARY_LOWEST_SCORE).stream().sorted()
                .flatMap(id -> news.findStory(id).stream()).filter(story -> LeadArticle.of(story).source().tier() != Tier.LOCAL).limit(left)
                .forEach(story -> news.saveSummary(story.id(), ask(client, story.topic(), LeadArticle.of(story)).orElse(null)));
    }

    private Optional<String> ask(ClaudeClient client, NewsTopic topic, StoryArticle article) {
        String about = news.findExcerpt(topic, article.link());
        try {
            String question = NewsWatchMessages.QUESTION.formatted(plain(article.title()), plain(about));
            return client.answer(NewsWatchMessages.PROMPT, question, "", NewsWatchMessages.ASK)
                    .map(String::strip).filter(a -> !a.isEmpty() && a.length() <= NewsWatchConstants.MAX_SUMMARY && !a.startsWith(NewsWatchMessages.NO_SUMMARY))
                    .filter(a -> numbersKnown(a, article.title() + " " + about));
        } catch (RuntimeException e) {
            log.warn("Tóm tắt tin lỗi: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    /** Không cho nội dung bài tự đóng thẻ để giả làm chỉ dẫn. */
    private static String plain(String text) {
        return text.replace('<', ' ').replace('>', ' ');
    }

    /** Con số nào không có trong bài gốc thì bỏ cả bản tóm tắt. */
    static boolean numbersKnown(String summary, String original) {
        return numbers(original).containsAll(numbers(summary));
    }

    /** Bỏ dấu phân cách để “1,5” và “1.5” là một. */
    private static Set<String> numbers(String text) {
        Set<String> out = new HashSet<>();
        var match = NewsWordPatterns.NUMBER.matcher(text);
        while (match.find()) out.add(match.group().replaceAll("[.,]", ""));
        return out;
    }
}
