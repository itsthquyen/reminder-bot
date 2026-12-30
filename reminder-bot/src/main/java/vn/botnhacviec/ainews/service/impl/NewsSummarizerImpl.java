package vn.botnhacviec.ainews.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.AiNewsMessages;
import vn.botnhacviec.ainews.constants.NewsWordPatterns;
import vn.botnhacviec.ainews.dto.StoryArticle;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.ainews.repository.NewsReaderRepository;
import vn.botnhacviec.ainews.service.NewsSummarizer;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.note.client.ClaudeClient;

import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Chỉ chạy khi chủ bot bật cả AI_ENABLED lẫn AI_NEWS_SUMMARY và có người đang đọc tin. AI không có công cụ nào để dùng. */
@Service
public class NewsSummarizerImpl implements NewsSummarizer {

    private static final Logger log = LoggerFactory.getLogger(NewsSummarizerImpl.class);

    private final AiNewsRepository news;
    private final NewsReaderRepository readers;
    private final ObjectProvider<ClaudeClient> claude;
    private final TimeProvider time;
    private final boolean enabled;
    private final int monthlyLimit;

    public NewsSummarizerImpl(AiNewsRepository news, NewsReaderRepository readers, ObjectProvider<ClaudeClient> claude, TimeProvider time,
            @Value("${app.ai-news.summary:false}") boolean enabled, @Value("${app.ai-news.monthly-limit:1000}") int monthlyLimit) {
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
        long left = Math.min(monthlyLimit - news.countSummarised(month), AiNewsConstants.MAX_SUMMARIES_PER_ROUND);
        if (left <= 0) return;
        news.findUnsummarised(now.minus(AiNewsConstants.DIGEST_LOOK_BACK).getEpochSecond(), AiNewsConstants.SUMMARY_LOWEST_SCORE).stream().sorted().limit(left)
                .forEach(id -> news.findStory(id).ifPresent(story -> news.saveSummary(id, ask(client, story.lead()).orElse(null))));
    }

    private static Optional<String> ask(ClaudeClient client, StoryArticle article) {
        String about = article.excerpt() == null ? "" : article.excerpt();
        try {
            return client.answer(AiNewsMessages.PROMPT, AiNewsMessages.QUESTION.formatted(plain(article.title()), plain(about)), "", AiNewsMessages.ASK)
                    .map(String::strip).filter(a -> !a.isEmpty() && a.length() <= AiNewsConstants.MAX_SUMMARY && !a.startsWith(AiNewsMessages.NO_SUMMARY))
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
