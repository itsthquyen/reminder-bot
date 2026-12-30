package vn.botnhacviec.ainews;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.dto.FetchedPage;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.ainews.service.NewsCollector;
import vn.botnhacviec.ainews.service.NewsDelivery;
import vn.botnhacviec.ainews.service.impl.NewsCollectorImpl;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/** Từ lúc trang gốc đăng bài tới lúc người dùng nhận tin, với các trang giả. */
class AiNewsFlowTest extends FlowTestBase {

    /** 09:00 giờ Việt Nam. */
    private static final Instant START = Instant.parse("2026-11-04T02:00:00Z");

    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired TimeProvider time;
    @Autowired TransactionTemplate tx;
    @Autowired AiNewsRepository news;
    @Autowired NewsDelivery delivery;
    @Autowired JdbcTemplate db;
    private final Map<NewsSource, List<String>> feeds = new ConcurrentHashMap<>();
    private final List<NewsSource> down = new ArrayList<>();
    private NewsCollector collector;
    private String chat;

    @BeforeEach
    void setup() {
        for (String table : List.of("ai_news_sent", "ai_news_less", "ai_news_reader", "ai_news_article", "ai_news_story", "ai_news_source"))
            db.update("delete from " + table);
        tg.clearFailures();
        clock.set(START);
        chat = UUID.randomUUID().toString();
        collector = freshBot();
        publish(NewsSource.OPENAI, "Introducing GPT-5 for everyone", "cu");
        say("bật tin AI");
        collector.collect();
    }

    /** Một bộ thu mới tinh, như khi bot vừa khởi động lại. */
    private NewsCollector freshBot() {
        return new NewsCollectorImpl(news, (url, etag, modified) -> {
            for (NewsSource s : NewsSource.values()) if (s.url().equals(url)) return down.contains(s) ? FetchedPage.FAILED : page(s);
            return new FetchedPage(true, false, "<title>Claude Opus 9 is here | Anthropic</title>".getBytes(StandardCharsets.UTF_8), null, null);
        }, time, tx);
    }

    private FetchedPage page(NewsSource source) {
        var items = feeds.getOrDefault(source, List.of());
        String body = switch (source.format()) {
            case FEED -> "<rss><channel>" + String.join("", items) + "</channel></rss>";
            case SITEMAP -> "<urlset><url><loc>" + (source == NewsSource.ANTHROPIC ? "https://www.anthropic.com" : source == NewsSource.XAI ? "https://x.ai"
                    : "https://mistral.ai") + "/news/cu</loc></url>" + String.join("", items) + "</urlset>";
            case LINKS -> "<a href=\"https://ai.meta.com/blog/cu/\">x</a>" + String.join("", items);
            case HACKER_NEWS -> "{\"hits\":[" + String.join(",", items) + "]}";
            case MODELS -> "{\"data\":[{\"id\":\"openai/cu\",\"name\":\"cũ\"}" + String.join("", items) + "]}";
        };
        return new FetchedPage(true, false, body.getBytes(StandardCharsets.UTF_8), null, null);
    }

    private void publish(NewsSource source, String title, String slug) {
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
    void bigNewsArrivesWithinFiveMinutesAndOnlyOnce() {
        assertThat(run(5)).as("bài có từ trước khi bật thì không gửi").isEmpty();
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        var sent = run(5);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Tin AI · OpenAI", "Introducing GPT-6", "https://example.com/OPENAI/gpt-6");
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
        assertThat(sent.getFirst().text()).contains("3 nguồn cùng đưa");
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
        assertThat(sent.getFirst().text()).contains("Tin AI trong ngày", "Google tests a new look").doesNotContain("Acme");
    }

    @Test
    void quietHoursHoldNewsUntilMorning() {
        db.update("update app_user set quiet_from='22:00',quiet_to='06:00' where id=(select user_id from channel_account where external_chat_id=?)", chat);
        clock.set(Instant.parse("2026-11-04T18:00:00Z"));
        run(5);
        publish(NewsSource.OPENAI, "Introducing GPT-6", "gpt-6");
        assertThat(run(10)).isEmpty();
        clock.set(Instant.parse("2026-11-04T23:00:10Z"));
        assertThat(run(1)).hasSize(1);
        say("tin AI ban đêm vẫn báo");
        clock.set(Instant.parse("2026-11-05T18:00:00Z"));
        publish(NewsSource.DEEPMIND, "Introducing Gemini 4", "gemini-4");
        assertThat(run(5)).hasSize(1);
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
        // 21:35, sau bản gom cuối ngày
        clock.set(Instant.parse("2026-11-04T14:35:00Z"));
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

    @Test
    void understandsHowPeopleAskAndLeavesOtherTalkAlone() {
        assertThat(say("tin AI hôm nay")).contains("chưa thấy tin AI");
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
