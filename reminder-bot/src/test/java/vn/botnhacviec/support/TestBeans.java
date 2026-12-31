package vn.botnhacviec.support;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.BankIntakeService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.linkdigest.service.PageMemory;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.newswatch.dto.FetchedPage;
import vn.botnhacviec.newswatch.service.NewsFetcher;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;

import java.time.Instant;

@TestConfiguration
public class TestBeans {

    @Bean
    @Primary
    public MutableClock testClock() {
        return new MutableClock(Instant.parse("2026-12-15T03:00:00Z")); // 10:00 giờ Việt Nam
    }

    /** Telegram giả (có nút bấm). */
    @Bean
    @Primary
    public FakeChannelAdapter fakeChannelAdapter() {
        return new FakeChannelAdapter();
    }

    @Bean
    @Primary
    public FakePages fakePages() {
        return new FakePages();
    }

    @Bean
    public TalkEvents talkEvents(MutableClock clock, ReminderDispatchJob reminders, FeatureTickJob features, FeatureContextService contexts, JdbcTemplate db, FakeChannelAdapter telegram, FakePages pages, PageMemory pageMemory, BankFeedService bankFeed, BankIntakeService intake,
                                 ObjectProvider<ConversationService> bot) {
        return new TalkEvents(clock, reminders, features, contexts, db, telegram, pages, pageMemory, bankFeed, intake, bot);
    }

    @Bean
    @Primary
    public FakeForecast fakeForecast(MutableClock clock) {
        return new FakeForecast(clock);
    }

    /**
     * Không bài kiểm thử nào được gọi báo thật. features.tick() chạy cả phần tin nóng, nên hễ có người dùng thử đã bật tin
     * là tin thật chảy vào kho dữ liệu dùng chung và làm hỏng bài khác.
     */
    @Bean
    @Primary
    public NewsFetcher noRealNews() {
        return (url, etag, lastModified) -> new FetchedPage(true, true, new byte[0], etag, lastModified);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public FakePrices fakeRates(MutableClock clock) {
        return new FakePrices(PriceKind.FX, clock);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public FakePrices fakeGold(MutableClock clock) {
        return new FakePrices(PriceKind.GOLD, clock);
    }

    /** AI giả (mặc định tắt). */
    @Bean
    public FakeClaude fakeClaude() {
        return new FakeClaude();
    }

    /** Zalo giả (không có nút bấm → bot gửi lựa chọn bằng số). */
    @Bean
    public FakeChannelAdapter fakeZalo() {
        return new FakeChannelAdapter(Channel.ZALO, false);
    }
}
