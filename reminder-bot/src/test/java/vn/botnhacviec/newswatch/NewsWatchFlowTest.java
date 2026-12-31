package vn.botnhacviec.newswatch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.newswatch.constants.NewsFormat;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.FetchedPage;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsCollector;
import vn.botnhacviec.newswatch.service.NewsDelivery;
import vn.botnhacviec.newswatch.service.impl.NewsCollectorImpl;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Từ lúc trang gốc đăng bài tới lúc người dùng nhận tin, với các trang giả. */
class NewsWatchFlowTest extends FlowTestBase {

    /** 09:00 giờ Việt Nam. */
    private static final Instant START = Instant.parse("2026-11-04T02:00:00Z");

    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired TimeProvider time;
    @Autowired TransactionTemplate tx;
    @Autowired NewsRepository news;
    @Autowired NewsDelivery delivery;
    @Autowired BriefingService briefing;
    @Autowired JdbcTemplate db;
    private final Map<NewsSource, List<String>> feeds = new ConcurrentHashMap<>();
    private final List<NewsSource> down = new ArrayList<>();
    private NewsCollector collector;
    private String chat;

    @BeforeEach
    void setup() {
        for (String table : List.of("news_sent", "news_less", "news_reader", "news_article", "news_story", "news_source"))
            db.update("delete from " + table);
        tg.clearFailures();
        clock.set(START.minus(Duration.ofHours(1)));
        publish(NewsSource.OPENAI, "Introducing GPT-5 for everyone", "cu");
        clock.set(START);
        chat = UUID.randomUUID().toString();
        collector = freshBot();
        say("bật tin AI");
        // Bản gom sáng đi chung với tin buổi sáng có bài kiểm thử riêng
        morningMessageAt(null);
        collector.collect();
        // Bản đầu tiên ngay sau khi bật có bài kiểm thử riêng
        delivery.deliver();
    }

    /** Một bộ thu mới tinh, như khi bot vừa khởi động lại. */
    private NewsCollector freshBot() {
        return new NewsCollectorImpl(news, (url, etag, modified) -> {
            // Một báo có thể dùng chung một trang cho cả hai chủ đề
            var same = Arrays.stream(NewsSource.values()).filter(s -> s.url().equals(url)).toList();
            if (!same.isEmpty()) return same.stream().anyMatch(down::contains) ? FetchedPage.FAILED : page(same);
            return new FetchedPage(true, false, "<title>Claude Opus 9 is here | Anthropic</title>".getBytes(StandardCharsets.UTF_8), null, null);
        }, time, tx);
    }

    private FetchedPage page(List<NewsSource> same) {
        NewsSource source = same.getFirst();
        var items = same.stream().flatMap(s -> feeds.getOrDefault(s, List.of()).stream()).toList();
        String body = switch (source.format()) {
            case FEED -> "<rss><channel>" + String.join("", items) + "</channel></rss>";
            case SITEMAP -> "<urlset><url><loc>" + (source == NewsSource.ANTHROPIC ? "https://www.anthropic.com" : source == NewsSource.XAI ? "https://x.ai"
                    : "https://mistral.ai") + "/news/cu</loc></url>" + String.join("", items) + "</urlset>";
            case NEWS_SITEMAP -> "<urlset>" + same.stream().map(s -> sitemapItem(s, "Bài cũ", "cu", START)).collect(Collectors.joining()) + String.join("", items) + "</urlset>";
            case LINKS -> "<a href=\"https://ai.meta.com/blog/cu/\">x</a>" + String.join("", items);
            case HACKER_NEWS -> "{\"hits\":[" + String.join(",", items) + "]}";
            case MODELS -> "{\"data\":[{\"id\":\"openai/cu\",\"name\":\"cũ\"}" + String.join("", items) + "]}";
        };
        return new FetchedPage(true, false, body.getBytes(StandardCharsets.UTF_8), null, null);
    }

    private static String sitemapItem(NewsSource source, String title, String slug, Instant at) {
        String section = source.topic() == NewsTopic.AI ? "/cong-nghe/" : "/the-gioi/";
        return "<url><loc>https://" + URI.create(source.url()).getHost() + section + slug + "</loc><news:news><news:publication_date>" + at
                + "</news:publication_date><news:title><![CDATA[" + title + "]]></news:title></news:news></url>";
    }

    private void publish(NewsSource source, String title, String slug) {
        if (source.format() == NewsFormat.NEWS_SITEMAP) {
            add(source, sitemapItem(source, title, slug, clock.instant()));
            return;
        }
        String at = DateTimeFormatter.RFC_1123_DATE_TIME.format(clock.instant().atOffset(ZoneOffset.UTC));
        add(source, "<item><title><![CDATA[" + title + "]]></title><link>https://example.com/" + source + "/" + slug + "</link><pubDate>" + at + "</pubDate></item>");
    }

    private void add(NewsSource source, String item) {
        feeds.computeIfAbsent(source, k -> new ArrayList<>()).add(item);
    }

    private String say(String text) {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Lan", text));
        return tg.last(chat).text();
    }

    /** null là tắt tin buổi sáng. */
    private void morningMessageAt(String time) {
        say("/tomtat " + (time == null ? "tat" : time));
        db.update("update app_user set last_digest_on=null where id=(select user_id from channel_account where external_user_id=?)", chat);
    }

    private static Instant vietnam(String local) {
        return LocalDateTime.parse(local).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant();
    }

    /** Như lúc chạy thật: mỗi phút cả phần tin nóng lẫn phần tin buổi sáng đều được gọi. */
    private List<OutgoingMessage> bothJobs(String from, int minutes) {
        clock.set(vietnam(from));
        int before = tg.to(chat).size();
        for (int i = 0; i < minutes; i++) {
            collector.collect();
            delivery.deliver();
            briefing.run();
            clock.advance(Duration.ofMinutes(1));
        }
        var all = tg.to(chat);
        return List.copyOf(all.subList(before, all.size()));
    }

    private void newsOfTheNight() {
        clock.set(vietnam("2026-11-04T21:30:00"));
        publish(NewsSource.OPENAI, "OpenAI developer dashboard gets a darker theme", "dashboard");
        publish(NewsSource.DEEPMIND, "Gemini app adds a study planner", "planner");
        run(2);
    }

    /** Cứ 30 giây một vòng quét, trong ngần ấy phút. Trả về các tin bot tự gửi. */
    private List<OutgoingMessage> run(int minutes) {
        int before = tg.to(chat).size();
        for (int i = 0; i < minutes * 2; i++) {
            clock.advance(Duration.ofSeconds(30));
            collector.collect();
            delivery.deliver();
        }
        var all = tg.to(chat);
        return List.copyOf(all.subList(before, all.size()));
    }

    private void tap(OutgoingMessage message, String label) {
        String data = message.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow().data();
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", UUID.randomUUID().toString(), data, "1", message.text()));
    }

    @Test
    void sevenOClockIsOneMessageNotTwo() {
        morningMessageAt("07:00");
        newsOfTheNight();
        say("nhắc tôi 9h sáng mai họp nhóm");
        var sent = bothJobs("2026-11-05T06:55:00", 45);
        assertThat(sent).as("một tin duy nhất, có cả việc hôm nay lẫn tin nóng").hasSize(1);
        assertThat(sent.getFirst().text()).startsWith("☀️ Chào buổi sáng").containsSubsequence("Họp nhóm", "Tin nóng từ tối qua", "developer dashboard");
        assertThat(sent.getFirst().links()).as("tiêu đề vẫn bấm được").extracting(OutgoingMessage.Link::url).contains("https://example.com/OPENAI/dashboard");
        publish(NewsSource.OPENAI, "OpenAI adds another small dashboard", "nho");
        assertThat(bothJobs("2026-11-05T11:55:00", 10)).as("bản trưa vẫn đi riêng, không nhắc lại tin sáng").singleElement()
                .satisfies(m -> assertThat(m.text()).startsWith("📰 Tin nóng trưa").contains("another small dashboard").doesNotContain("developer dashboard"));
    }

    @Test
    void theDigestWaitsForAMorningMessageThatComesALittleLater() {
        morningMessageAt("07:45");
        newsOfTheNight();
        assertThat(bothJobs("2026-11-05T06:58:00", 45)).as("chưa tới giờ tin buổi sáng").isEmpty();
        assertThat(bothJobs("2026-11-05T07:43:00", 40)).singleElement()
                .satisfies(m -> assertThat(m.text()).contains("Chào buổi sáng", "Tin nóng từ tối qua", "developer dashboard"));
    }

    /** Chat đang khóa và hôm nay không có việc gì: chào thôi, đừng báo là có việc. */
    @Test
    void aLockedChatIsNotToldAboutWorkThatDoesNotExist() {
        morningMessageAt("07:00");
        newsOfTheNight();
        db.update("update app_user set pin_hash='x' where id=(select user_id from channel_account where external_user_id=?)", chat);
        db.update("update channel_account set unlocked_until=-1 where external_user_id=?", chat);
        assertThat(bothJobs("2026-11-05T06:58:00", 10)).singleElement()
                .satisfies(m -> assertThat(m.text()).startsWith("☀️ Chào buổi sáng!").contains("developer dashboard").doesNotContain("có việc hôm nay"));
    }

    @Test
    void withoutAMorningMessageTheDigestGoesByItself() {
        newsOfTheNight();
        assertThat(bothJobs("2026-11-05T06:58:00", 40)).singleElement().satisfies(m -> assertThat(m.text()).startsWith("☀️ Tin nóng sáng 05/11"));
        morningMessageAt("10:00");
        clock.set(vietnam("2026-11-05T21:30:00"));
        publish(NewsSource.OPENAI, "OpenAI adds another small dashboard", "nho");
        assertThat(bothJobs("2026-11-06T06:58:00", 40)).as("tin buổi sáng lúc 10 giờ thì quá muộn để chờ").first()
                .satisfies(m -> assertThat(m.text()).startsWith("☀️ Tin nóng sáng 06/11"));
    }

    @Test
    void aMorningMessageThatCannotBeSentGivesTheDigestBack() {
        morningMessageAt("07:00");
        newsOfTheNight();
        tg.failFor(chat, ChannelException.Kind.TEMPORARY);
        assertThat(bothJobs("2026-11-05T07:00:00", 1)).isEmpty();
        tg.clearFailures();
        assertThat(bothJobs("2026-11-05T07:01:00", 3)).as("tin buổi sáng hỏng thì bản gom tự đi ở vòng sau").singleElement()
                .satisfies(m -> assertThat(m.text()).startsWith("☀️ Tin nóng sáng 05/11").contains("developer dashboard"));
    }

    @Test
    void bigNewsArrivesWithinFiveMinutesAndOnlyOnce() {
        assertThat(run(5)).as("bài có từ trước khi bật thì không gửi").isEmpty();
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        var sent = run(5);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin AI · OpenAI", "Introducing GPT-6");
        assertThat(sent.getFirst().plainText()).contains("Introducing GPT-6\nhttps://example.com/OPENAI/gpt-6");
        assertThat(run(10)).isEmpty();
        assertThat(say("sao tin này báo ngay")).contains("7 điểm", "trang chính thức");
    }

    @Test
    void restartNeitherRepeatsNorMissesNews() {
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(5)).hasSize(1);
        // Bot ngắt 40 phút, trong lúc đó có bài mới
        publish(NewsSource.DEEPMIND, "Introducing Gemini 4", "gemini-4");
        clock.advance(Duration.ofMinutes(40));
        collector = freshBot();
        var sent = run(5);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Gemini 4");
    }

    @Test
    void turningOnAgainBringsOneDigestInsteadOfOldAlerts() {
        run(5);
        say("tắt tin AI");
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        clock.advance(Duration.ofHours(9));
        assertThat(say("bật tin AI")).contains("Vài phút nữa mình gửi tin 24 giờ qua");
        var first = run(10);
        assertThat(first).hasSize(1);
        assertThat(first.getFirst().text()).startsWith("📰 Tin nóng 24 giờ qua").contains("Introducing GPT-6").doesNotContain("GPT-5");
        assertThat(say("bật tin AI")).as("đang bật sẵn thì không hứa gửi nữa").doesNotContain("Vài phút nữa");
        publish(NewsSource.DEEPMIND, "Introducing Gemini 4", "gemini-4");
        assertThat(run(5)).hasSize(1);
    }

    @Test
    void brokenSourcesDoNotStopTheOthers() {
        down.addAll(List.of(NewsSource.ANTHROPIC, NewsSource.GOOGLE, NewsSource.TECHCRUNCH, NewsSource.VERGE, NewsSource.META));
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(5)).hasSize(1);
        assertThat(run(15)).isEmpty();
        assertThat(say("tin AI trạng thái")).contains("Đang hỏng", "Anthropic");
        down.clear();
        add(NewsSource.ANTHROPIC, "<url><loc>https://www.anthropic.com/news/opus-9</loc></url>");
        var sent = run(65);
        assertThat(sent).as("nguồn sống lại thì đọc tiếp").hasSize(1);
        assertThat(sent.getFirst().text()).contains("Claude Opus 9 is here").doesNotContain("| Anthropic");
    }

    @Test
    void sameStoryFromManySourcesIsSentOnce() {
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(5)).hasSize(1);
        publish(NewsSource.TECHCRUNCH, "OpenAI launches GPT-6, its new flagship model", "a");
        publish(NewsSource.VERGE, "OpenAI releases GPT-6", "b");
        assertThat(run(10)).isEmpty();
    }

    @Test
    void pressStoryBecomesBigWhenThreeSourcesCarryIt() {
        publish(NewsSource.TECHCRUNCH, "Regulators open antitrust case over Nvidia chip bundling", "a");
        assertThat(run(10)).isEmpty();
        publish(NewsSource.VERGE, "Nvidia faces antitrust case over chip bundling from regulators", "b");
        publish(NewsSource.ARS, "Antitrust regulators target Nvidia over chip bundling", "c");
        var sent = run(10);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("3 báo đưa: TechCrunch, The Verge, Ars Technica");
    }

    @Test
    void ordinaryNewsWaitsForTheDigest() {
        publish(NewsSource.TECHCRUNCH, "Google tests a new look for Gemini", "a");
        publish(NewsSource.GENK, "Google thử giao diện khác cho trợ lý", "b");
        publish(NewsSource.OPENAI, "How Acme uses ChatGPT to answer customers", "c");
        assertThat(run(20)).isEmpty();
        clock.set(Instant.parse("2026-11-04T04:59:00Z"));
        var sent = run(10);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin nóng trưa 04/11", "🤖 AI", "Google tests a new look").doesNotContain("Acme");
    }

    @Test
    void quietHoursHoldNewsUntilMorning() {
        db.update("update app_user set quiet_from='22:00',quiet_to='06:00' where id=(select user_id from channel_account where external_chat_id=?)", chat);
        clock.set(Instant.parse("2026-11-04T18:00:00Z"));
        run(5);
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(10)).isEmpty();
        clock.set(Instant.parse("2026-11-04T23:00:10Z"));
        // 06:00, chưa tới bản gom sáng
        assertThat(run(1)).hasSize(1);
        say("tin AI ban đêm vẫn báo");
        clock.set(Instant.parse("2026-11-05T18:00:00Z"));
        publish(NewsSource.DEEPMIND, "Introducing Gemini 4", "gemini-4");
        assertThat(run(5)).hasSize(1);
    }

    @Test
    void nightHoldsNewsEvenWhenNoQuietHoursAreSet() {
        // 22:00, tài khoản này chưa đặt giờ yên lặng
        clock.set(Instant.parse("2026-11-04T15:00:00Z"));
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(10)).isEmpty();
        clock.set(Instant.parse("2026-11-04T23:59:00Z"));
        assertThat(run(1)).as("06:59 vẫn giữ, 07:00 thì gửi").hasSize(1);
        assertThat(tg.last(chat).text()).contains("Introducing GPT-6");
    }

    // ------------------------------------------------------------------ vừa bật

    /** Một người mới, bot chưa từng đọc nguồn nào, bài đã có sẵn trên các trang từ mấy giờ trước. */
    private void newcomer(Instant at) {
        for (String table : List.of("news_sent", "news_reader", "news_article", "news_story", "news_source")) db.update("delete from " + table);
        feeds.clear();
        clock.set(at.minus(Duration.ofHours(30)));
        publish(NewsSource.OPENAI, "Introducing GPT-5 for everyone", "cu");
        clock.set(at.minus(Duration.ofHours(5)));
        publish(NewsSource.DEEPMIND, "Introducing Gemini 4", "gemini-4");
        publish(NewsSource.VNEXPRESS_WORLD, "Mỹ tập kích vào Venezuela", "a");
        clock.set(at.minus(Duration.ofHours(4)));
        publish(NewsSource.DAN_TRI, "Mỹ tấn công Venezuela trong đêm", "a");
        clock.set(at.minus(Duration.ofMinutes(20)));
        publish(NewsSource.TECHCRUNCH, "Regulators open antitrust case over Nvidia chip bundling", "a");
        clock.set(at);
        collector = freshBot();
        chat = UUID.randomUUID().toString();
    }

    @Test
    void firstDigestComesRightAfterTurningOn() {
        // 15:00, còn năm tiếng nữa mới tới bản gom tối
        newcomer(Instant.parse("2026-11-04T08:00:00Z"));
        assertThat(say("tin AI hôm nay")).contains("Bạn chưa bật tin AI");
        assertThat(say("bật tin hot")).contains("Vài phút nữa mình gửi tin 24 giờ qua");
        assertThat(say("tin hot")).contains("Mình đang đọc các báo");
        var sent = run(10);
        assertThat(sent).as("một bản duy nhất, không báo dồn tin cũ").hasSize(1);
        assertThat(sent.getFirst().text()).startsWith("📰 Tin nóng 24 giờ qua").contains("🌏 CHÍNH TRỊ", "Venezuela", "🤖 AI", "Introducing Gemini 4", "Nvidia")
                .doesNotContain("GPT-5");
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(5)).as("từ đây tin lớn báo ngay như thường").hasSize(1);
        clock.set(Instant.parse("2026-11-04T12:59:00Z"));
        publish(NewsSource.TECHCRUNCH, "Google tests a new look for Gemini", "b");
        var evening = run(10);
        assertThat(evening).hasSize(1);
        assertThat(evening.getFirst().text()).contains("Tin nóng tối 04/11", "new look").doesNotContain("Nvidia", "Venezuela", "GPT-6");
    }

    @Test
    void firstDigestReplacesTheOneThatIsDueAtThatMoment() {
        // 12:05, bản gom trưa đang tới lượt
        newcomer(Instant.parse("2026-11-04T05:05:00Z"));
        say("bật tin hot");
        assertThat(run(20)).hasSize(1);
        assertThat(tg.last(chat).text()).startsWith("📰 Tin nóng 24 giờ qua");
    }

    @Test
    void firstDigestIsTriedAgainWhenItCouldNotBeSent() {
        newcomer(Instant.parse("2026-11-04T08:00:00Z"));
        say("bật tự động");
        tg.failFor(chat, ChannelException.Kind.TEMPORARY);
        assertThat(run(5)).isEmpty();
        tg.clearFailures();
        assertThat(run(12)).hasSize(1);
        assertThat(tg.last(chat).text()).startsWith("📰 Tin nóng 24 giờ qua");
    }

    @Test
    void storyFromBeforeTurningOnStillBreaksWhenMorePapersCarryIt() {
        newcomer(Instant.parse("2026-11-04T08:00:00Z"));
        clock.set(Instant.parse("2026-11-04T07:50:00Z"));
        publish(NewsSource.VNEXPRESS_WORLD, "Quân đội Peru đảo chính, chiếm quốc hội", "p");
        clock.set(Instant.parse("2026-11-04T08:00:00Z"));
        say("bật tin hot");
        assertThat(run(5)).hasSize(1);
        publish(NewsSource.DAN_TRI, "Quân đội Peru đảo chính, phong tỏa quốc hội", "p");
        publish(NewsSource.VOV, "Đảo chính ở Peru, quân đội chiếm quốc hội", "p");
        var sent = run(6);
        assertThat(sent).as("mới là một dòng trong bản đầu tiên, giờ ba báo đưa thì phải báo").hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin chính trị", "Peru", "3 báo đưa");
        assertThat(run(10)).isEmpty();
    }

    @Test
    void nightNewsThatGrowsDuringTheDayIsStillAnnounced() {
        // Tin ra lúc 3 giờ sáng ở Mỹ, sáng ra chỉ là một dòng trong bản gom
        clock.set(Instant.parse("2026-11-04T20:00:00Z"));
        publish(NewsSource.THE_DECODER, "Elon Musk's SpaceXSI reportedly trained Grok on Claude's answers", "a");
        run(5);
        clock.set(Instant.parse("2026-11-05T00:00:10Z"));
        var morning = run(3);
        assertThat(morning).hasSize(1);
        assertThat(morning.getFirst().text()).startsWith("☀️ Tin nóng sáng 05/11").contains("trained Grok on Claude");
        // Tới trưa báo Việt mới viết lại, mỗi nơi một kiểu
        clock.set(Instant.parse("2026-11-05T02:00:00Z"));
        publish(NewsSource.DAN_TRI_TECH, "SpaceX bị cáo buộc bí mật dùng AI Claude để huấn luyện Grok", "b");
        var sent = run(10);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin AI · Dân trí", "SpaceX bị cáo buộc", "2 báo đưa: The Decoder, Dân trí");
        publish(NewsSource.GENK, "SpaceX bị tố lén dùng Claude dạy Grok suốt hơn một năm, Elon Musk đáp trả", "c");
        assertThat(run(15)).as("đã báo ngay rồi thì thôi").isEmpty();
    }

    @Test
    void ownKeywordsAreSentRightAway() {
        assertThat(say("theo dõi thêm Perplexity")).contains("Perplexity");
        publish(NewsSource.TECHCRUNCH, "Perplexity redesigns its browser", "a");
        assertThat(run(6)).hasSize(1);
        assertThat(say("sao tin này báo ngay")).contains("từ khóa");
        assertThat(say("bỏ theo dõi Perplexity")).contains("Đã bỏ");
        publish(NewsSource.TECHCRUNCH, "Perplexity hires a designer for tablets", "b");
        assertThat(run(6)).isEmpty();
    }

    @Test
    void limitsHowManyInterruptionsPerHour() {
        String[] names = {"Introducing Sora 7 video studio", "Introducing Atlas browser memory", "Introducing Codex cloud workers", "Introducing Whisper offline edition"};
        for (int i = 0; i < names.length; i++) publish(NewsSource.OPENAI, names[i], "x" + i);
        var sent = run(10);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("2 tin AI đáng chú ý");
    }

    @Test
    void lessOfThisKindStopsAfterThreeTaps() {
        // 13:35, sau bản gom trưa
        clock.set(Instant.parse("2026-11-04T06:35:00Z"));
        run(5);
        String[] names = {"Introducing Sora 7 video studio", "Introducing Atlas browser memory", "Introducing Codex cloud workers"};
        for (String name : names) {
            publish(NewsSource.OPENAI, name, name.replace(' ', '-'));
            tap(run(5).getFirst(), "Bớt loại này");
            clock.advance(Duration.ofMinutes(61));
        }
        assertThat(tg.last(chat).text()).contains("thôi báo ngay kiểu “ra mắt”");
        publish(NewsSource.OPENAI, "Introducing Whisper offline edition", "w");
        assertThat(run(5)).isEmpty();
        assertThat(say("tin AI báo lại đủ loại")).contains("báo lại đủ");
        assertThat(run(1)).hasSize(1);
    }

    @Test
    void savesToNotesAndKeepsTheMessage() {
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        tap(run(5).getFirst(), "Lưu lại");
        assertThat(tg.last(chat).text()).contains("Introducing GPT-6", "Đã lưu vào ghi chú");
        assertThat(tg.last(chat).buttons().toString()).doesNotContain("Lưu lại");
    }

    @Test
    void officialPostAndModelListAreOneStory() {
        add(NewsSource.OPENROUTER, ",{\"id\":\"openai/gpt-6\",\"name\":\"OpenAI: GPT-6\"}");
        assertThat(run(11)).hasSize(1);
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(5)).isEmpty();
    }

    @Test
    void newModelsFromBigLabsAreBigNews() {
        add(NewsSource.OPENROUTER, ",{\"id\":\"openai/gpt-6\",\"name\":\"OpenAI: GPT-6\"},{\"id\":\"openai/gpt-6:free\",\"name\":\"OpenAI: GPT-6 (free)\"},{\"id\":\"tiny/llm\",\"name\":\"Tiny\"}");
        var sent = run(11);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("OpenRouter", "GPT-6").doesNotContain("free", "Tiny");
    }

    @Test
    void failedDeliveryIsTriedAgain() {
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        tg.failFor(chat, ChannelException.Kind.TEMPORARY);
        assertThat(run(5)).isEmpty();
        tg.clearFailures();
        assertThat(run(12)).hasSize(1);
    }

    @Test
    void incidentsOnlyForThoseWhoAsked() {
        publish(NewsSource.OPENAI_STATUS, "Elevated errors in ChatGPT", "i1");
        assertThat(run(6)).isEmpty();
        say("tin AI báo cả sự cố");
        assertThat(run(1)).hasSize(1);
    }

    // ------------------------------------------------------------------ tin chính trị

    private void followPolitics() {
        assertThat(say("bật tin hot")).contains("chính trị và AI", "tắt tin hot");
        collector.collect();
        delivery.deliver();
    }

    @Test
    void politicsBreaksWhenPapersAgreeInAnyLanguage() {
        followPolitics();
        publish(NewsSource.AL_JAZEERA, "US strikes targets in Venezuela", "a");
        assertThat(run(10)).as("mới một báo").isEmpty();
        publish(NewsSource.VNEXPRESS_WORLD, "Mỹ tập kích vào Venezuela", "b");
        var sent = run(6);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin chính trị · VnExpress", "Mỹ tập kích vào Venezuela", "2 báo đưa: Al Jazeera, VnExpress");
        assertThat(say("sao tin này báo ngay")).contains("việc vừa xảy ra", "2 báo cùng đưa");
    }

    @Test
    void oneListingServesBothTopics() {
        followPolitics();
        // Cùng một danh sách của Tuổi Trẻ, bài thứ ba thuộc cả hai chủ đề
        publish(NewsSource.TUOI_TRE, "Quốc hội Thái Lan bỏ phiếu bầu thủ tướng", "a");
        publish(NewsSource.TUOI_TRE, "ChatGPT có giao diện mới", "b");
        publish(NewsSource.TUOI_TRE, "Quốc hội Mỹ chất vấn lãnh đạo OpenAI", "c");
        publish(NewsSource.TUOI_TRE, "Bão số 9 vào Biển Đông", "d");
        run(6);
        assertThat(db.queryForList("select topic || ' ' || title from news_article where title like '%Quốc hội%' or title like '%ChatGPT%' or title like '%Bão%'", String.class))
                .containsExactlyInAnyOrder("POLITICS Quốc hội Thái Lan bỏ phiếu bầu thủ tướng", "AI ChatGPT có giao diện mới",
                        "POLITICS Quốc hội Mỹ chất vấn lãnh đạo OpenAI", "AI Quốc hội Mỹ chất vấn lãnh đạo OpenAI");
    }

    @Test
    void foreignOnlyNewsWaitsALittleForAVietnamesePaper() {
        followPolitics();
        publish(NewsSource.AL_JAZEERA, "Coup under way in Peru as army seizes parliament", "a");
        publish(NewsSource.DW, "Peru army seizes parliament in coup", "b");
        assertThat(run(10)).isEmpty();
        var sent = run(12);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Peru");
    }

    @Test
    void laterTurnsAtTheSameHotSpotWaitForTheDigestButNewEventsDoNot() {
        followPolitics();
        publish(NewsSource.VNEXPRESS_WORLD, "Mỹ tập kích vào Venezuela", "a");
        publish(NewsSource.DAN_TRI, "Mỹ tấn công Venezuela trong đêm", "a");
        publish(NewsSource.VOV, "Mỹ không kích thủ đô Venezuela", "a");
        assertThat(run(6)).hasSize(1);
        for (NewsSource paper : List.of(NewsSource.VNEXPRESS_WORLD, NewsSource.DAN_TRI, NewsSource.VOV, NewsSource.TUOI_TRE, NewsSource.THANH_NIEN_WORLD))
            publish(paper, "Người dân thủ đô Venezuela xếp hàng mua lương thực, quân đội phát nước", "b" + paper);
        assertThat(run(6)).as("diễn biến tiếp").isEmpty();
        publish(NewsSource.VNEXPRESS_WORLD, "Venezuela cắt quan hệ ngoại giao với Mỹ", "c");
        publish(NewsSource.DAN_TRI, "Venezuela tuyên bố cắt quan hệ ngoại giao với Mỹ", "c");
        var sent = run(6);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("cắt quan hệ ngoại giao");
    }

    @Test
    void ceremoniesAndAccidentsNeverInterrupt() {
        followPolitics();
        for (NewsSource paper : List.of(NewsSource.NHAN_DAN, NewsSource.VOV, NewsSource.VIETNAM_PLUS_HOME, NewsSource.VNEXPRESS_HOME, NewsSource.DAN_TRI, NewsSource.TUOI_TRE))
            publish(paper, "Thủ tướng dự hội nghị tổng kết công tác năm 2026 của ngành Tài chính", "h" + paper);
        for (NewsSource paper : List.of(NewsSource.VNEXPRESS_HOME, NewsSource.DAN_TRI, NewsSource.TUOI_TRE, NewsSource.THANH_NIEN_HOME, NewsSource.VIETNAMNET))
            publish(paper, "Xe tải lật trên cao tốc, ùn tắc kéo dài nhiều giờ", "x" + paper);
        assertThat(run(20)).isEmpty();
    }

    @Test
    void oneDigestCoversBothTopicsAndOffersMore() {
        followPolitics();
        publish(NewsSource.TECHCRUNCH, "Google tests a new look for Gemini", "a");
        String[] provinces = {"Cà Mau", "Lào Cai", "Quảng Trị", "Đắk Lắk", "Hải Phòng", "Tây Ninh", "Phú Thọ", "Đồng Nai", "Khánh Hòa", "Nghệ An"};
        String[] topics = {"bí thư tỉnh ủy mới", "phó bí thư thành ủy", "đại biểu quốc hội trẻ", "chính sách đất rừng", "đại biểu chuyên trách", "biên giới trên bộ", "bộ máy cấp xã",
                "bầu bổ sung ủy ban nhân dân", "lãnh sự quán mới", "chủ tịch hội đồng nhân dân mới"};
        for (int i = 0; i < provinces.length; i++) {
            publish(NewsSource.VNEXPRESS_HOME, provinces[i] + ": " + topics[i], "t" + i);
            publish(NewsSource.DAN_TRI, provinces[i] + " có " + topics[i], "t" + i);
        }
        run(6);
        clock.set(Instant.parse("2026-11-04T04:59:00Z"));
        var sent = run(3);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin nóng trưa", "🌏 CHÍNH TRỊ", "🤖 AI", "Google tests a new look", "và 1 báo khác");
        assertThat(sent.getFirst().links()).hasSize(9);
        tap(sent.getFirst(), "Xem thêm");
        assertThat(tg.last(chat).text()).contains("Tin khác trong ngày").doesNotContain("Google tests");
        assertThat(tg.last(chat).links()).hasSize(2);
        assertThat(tg.last(chat).buttons()).isEmpty();
        assertThat(say("xem thêm tin chính trị")).contains("Hết tin đáng chú ý");
    }

    @Test
    void morningDigestWaitsForTheEndOfQuietHours() {
        followPolitics();
        db.update("update app_user set quiet_from='22:00',quiet_to='07:30' where id=(select user_id from channel_account where external_chat_id=?)", chat);
        clock.set(Instant.parse("2026-11-04T23:40:00Z"));
        publish(NewsSource.VOV, "Quốc hội Thái Lan bỏ phiếu bầu thủ tướng", "a");
        assertThat(run(45)).isEmpty();
        assertThat(run(10)).hasSize(1);
        assertThat(tg.last(chat).text()).contains("Tin nóng sáng 05/11");
    }

    @Test
    void accentedKeywordsMeanWhatTheySay() {
        followPolitics();
        assertThat(say("tin chính trị theo dõi thêm Bỉ")).contains("“Bỉ”");
        publish(NewsSource.VOV, "Tổng thống Peru bị chất vấn về ngân sách", "a");
        assertThat(run(6)).as("bị không phải là Bỉ").isEmpty();
        publish(NewsSource.VOV, "Chính phủ Bỉ họp về ngân sách", "b");
        assertThat(run(6)).hasSize(1);
    }

    @Test
    void topicsAreTurnedOnAndOffSeparately() {
        assertThat(say("tin chính trị")).as("chưa bật thì tin hằng ngày trả lời").doesNotContain("24 giờ qua");
        assertThat(say("tự động báo tin hot chính trị cho mình")).contains("Đã bật tin nóng: chính trị.");
        assertThat(say("tin chính trị hôm nay")).contains("Mình đang đọc các báo");
        run(1);
        assertThat(say("tin chính trị hôm nay")).contains("chưa thấy tin chính trị nào");
        assertThat(say("tin hot trạng thái")).contains("🌏 Tin chính trị đang bật", "🤖 Tin AI đang bật");
        assertThat(say("tắt tin AI")).contains("Đã tắt tin nóng: AI.");
        assertThat(say("tin AI trạng thái")).contains("đang tắt");
        assertThat(say("tin chính trị trạng thái")).contains("đang bật", "Nguồn: 17");
        assertThat(say("tắt tin hot")).contains("chính trị và AI");
        publish(NewsSource.VNEXPRESS_WORLD, "Mỹ tập kích vào Venezuela", "a");
        publish(NewsSource.DAN_TRI, "Mỹ tập kích vào Venezuela", "a");
        assertThat(run(6)).isEmpty();
    }

    @Test
    void understandsAskingForEverythingAutomatically() {
        for (String said : List.of("hãy làm tự động cho tôi các tin hot chính trị, AI đầy đủ được không", "bật tin chính trị và AI", "tự động gửi tin hot cho tôi",
                "theo dõi tin nóng chính trị, AI", "khi có tin hot thì báo ngay cho mình nhé", "bật tin nóng 24/24"))
            assertThat(say(said)).as(said).contains("Đã bật tin nóng: chính trị và AI.");
    }

    @Test
    void askingWhyNothingCameOffersToTurnItOn() {
        say("tắt tin hot");
        for (String said : List.of("sao không thấy tin AI", "sao hôm nay không có tin AI nào", "sao cả ngày hôm nay tôi không thấy thông báo gì về AI", "sao chưa gửi tin AI cho mình"))
            assertThat(say(said)).as(said).contains("Bạn chưa bật tin AI");
        tap(tg.last(chat), "Bật ngay");
        assertThat(tg.last(chat).text()).contains("Đã bật tin nóng: AI.");
        assertThat(say("sao không thấy tin AI")).contains("Mình vẫn đang theo dõi tin AI", "tin AI tất cả");
        assertThat(say("sao không thấy tin hot")).contains("Bạn chưa bật tin chính trị");
    }

    @Test
    void understandsWantingNewsEveryDay() {
        for (String said : List.of("gửi tin AI mỗi ngày cho tôi", "mỗi ngày gửi tin AI cho tôi", "sáng nào cũng gửi tin AI cho mình", "tôi muốn nhận tin AI", "cập nhật tin tức AI hằng ngày",
                "bật thông báo AI", "mình muốn được nhận thông báo tin AI")) {
            say("tắt tin AI");
            assertThat(say(said)).as(said).contains("Đã bật tin nóng: AI.");
        }
        for (String said : List.of("gửi tin AI cho tôi", "cập nhật tin AI cho mình", "có gì mới về AI không", "gửi cho tôi tin AI"))
            assertThat(say(said)).as(said).contains("Tin nóng 24 giờ qua");
        for (String said : List.of("sao không thấy ai", "thông báo cho mẹ là tôi về muộn", "sao không báo cho tôi")) assertThat(say(said)).as(said).doesNotContain("tin AI", "tin nóng");
    }

    @Test
    void understandsHowPeopleAskAndLeavesOtherTalkAlone() {
        assertThat(say("tin AI hôm nay")).contains("Tin nóng 24 giờ qua", "GPT-5");
        assertThat(say("có tin AI mới thì báo ngay cho mình")).contains("Đã bật");
        assertThat(say("tin AI tất cả")).contains("có tin là báo");
        assertThat(say("tin AI chỉ tin lớn")).contains("chỉ tin lớn");
        assertThat(say("tắt tin AI")).contains("Đã tắt");
        assertThat(say("tin ai bây giờ")).doesNotContain("Tin AI");
        assertThat(say("biết tin ai đây")).doesNotContain("Tin AI");
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(5)).as("đã tắt").isEmpty();
    }
}
