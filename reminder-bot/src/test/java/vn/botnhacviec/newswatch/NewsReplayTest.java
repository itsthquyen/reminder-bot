package vn.botnhacviec.newswatch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.newswatch.constants.NewsFormat;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.dto.FetchedPage;
import vn.botnhacviec.newswatch.dto.NewsItem;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsDelivery;
import vn.botnhacviec.newswatch.service.impl.NewsCollectorImpl;
import vn.botnhacviec.newswatch.utils.NewsReader;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

/**
 * Chạy lại tin thật đã ghi qua đúng đường đi của bot, để xem sẽ báo những gì và lúc nào. Không chạy mặc định:
 * mvn test -Dtest=NewsReplayTest -Dnews.replay=thư-mục, trong đó có urls.json và các tệp mã.giây.gz.
 */
@EnabledIfSystemProperty(named = "news.replay", matches = ".+")
class NewsReplayTest extends FlowTestBase {

    private static final ZoneId HOME = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired TimeProvider time;
    @Autowired TransactionTemplate tx;
    @Autowired NewsRepository news;
    @Autowired NewsDelivery delivery;

    @Test
    void replaysRecordedNews() throws Exception {
        Path folder = Path.of(System.getProperty("news.replay"));
        Map<NewsSource, List<NewsItem>> items = load(folder);
        Instant end = items.values().stream().flatMap(List::stream).map(NewsItem::at).max(Instant::compareTo).orElseThrow().plus(Duration.ofMinutes(20));
        Instant start = end.minus(Duration.ofHours(Integer.getInteger("news.hours", 60)));
        String chat = UUID.randomUUID().toString();
        clock.set(start);
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Lan", "bật tin hot"));
        var collector = new NewsCollectorImpl(news, (url, etag, modified) -> page(url, items, clock.instant()), time, tx);
        try (var out = new PrintStream(folder.resolve("ket-qua.txt").toFile(), StandardCharsets.UTF_8)) {
            int before = tg.to(chat).size();
            for (Instant now = start; now.isBefore(end); now = now.plus(Duration.ofMinutes(5))) {
                clock.set(now);
                collector.collect();
                delivery.deliver();
                var all = tg.to(chat);
                for (var message : all.subList(before, all.size())) out.println("=== " + SHOWN.format(now.atZone(HOME)) + "\n" + message.text() + "\n");
                before = all.size();
            }
            out.println("######## CÁC CHUYỆN NHIỀU BÁO NHẤT");
            news.findStories(start.getEpochSecond()).stream().sorted(java.util.Comparator.comparingInt(s -> -s.papers().size())).limit(60).forEach(s -> {
                out.println("\n" + s.score() + " điểm · " + s.tag() + " · " + s.topic() + " · " + s.reasons());
                s.articles().forEach(a -> out.println("   " + SHOWN.format(Instant.ofEpochSecond(a.publishedAt()).atZone(HOME)) + " " + a.source().shown() + ": " + a.title()));
            });
        }
    }

    /** Gộp mọi lần ghi của một nguồn. Bài không có ngày thì coi như ra lúc ghi thấy lần đầu. */
    private static Map<NewsSource, List<NewsItem>> load(Path folder) throws Exception {
        var names = new ObjectMapper().readTree(folder.resolve("urls.json").toFile());
        Map<NewsSource, List<NewsItem>> out = new EnumMap<>(NewsSource.class);
        for (NewsSource source : NewsSource.values()) {
            String name = names.path(source.url()).asString("");
            if (name.isEmpty()) {
                System.out.println("Chưa ghi nguồn " + source);
                continue;
            }
            Map<String, NewsItem> all = new LinkedHashMap<>();
            try (var files = Files.list(folder)) {
                for (Path file : files.filter(f -> f.getFileName().toString().startsWith(name + ".")).sorted().toList()) {
                    long at = Long.parseLong(file.getFileName().toString().split("\\.")[1]);
                    try (var in = new GZIPInputStream(Files.newInputStream(file))) {
                        for (var item : NewsReader.read(source, in.readAllBytes())) all.putIfAbsent(item.link(), item.at() != null ? item
                                : new NewsItem(item.link(), item.title(), item.excerpt(), Instant.ofEpochSecond(at > 1e11 ? at / 1000 : at)));
                    } catch (Exception e) {
                        System.out.println("Không đọc được " + file + ": " + e);
                    }
                }
            }
            if (source.format() == NewsFormat.FEED || source.format().dated()) out.put(source, List.copyOf(all.values()));
        }
        return out;
    }

    /** Trang như nó từng hiện ra vào giờ này, viết lại thành RSS. Bài thường lên danh sách chậm hơn giờ đăng ghi trên bài vài phút. */
    private static FetchedPage page(String url, Map<NewsSource, List<NewsItem>> items, Instant now) {
        var body = new StringBuilder();
        var format = NewsFormat.FEED;
        for (var entry : items.entrySet()) {
            if (!entry.getKey().url().equals(url)) continue;
            format = entry.getKey().format();
            for (var item : entry.getValue()) {
                if (item.at().isAfter(now.minus(Duration.ofMinutes(5))) || item.title() == null) continue;
                String title = "<![CDATA[" + item.title() + "]]>", link = "<![CDATA[" + item.link() + "]]>";
                if (format == NewsFormat.NEWS_SITEMAP) body.append("<url><loc>").append(link).append("</loc><news:publication_date>").append(item.at())
                        .append("</news:publication_date><news:title>").append(title).append("</news:title></url>");
                else if (format == NewsFormat.FEED) body.append("<item><title>").append(title).append("</title><link>").append(link).append("</link><description><![CDATA[")
                        .append(item.excerpt() == null ? "" : item.excerpt()).append("]]></description><pubDate>")
                        .append(DateTimeFormatter.RFC_1123_DATE_TIME.format(item.at().atOffset(ZoneOffset.UTC))).append("</pubDate></item>");
            }
        }
        if (body.isEmpty()) return FetchedPage.FAILED;
        String shown = format == NewsFormat.NEWS_SITEMAP ? "<urlset>" + body + "</urlset>" : "<rss><channel>" + body + "</channel></rss>";
        return new FetchedPage(true, false, shown.getBytes(StandardCharsets.UTF_8), null, null);
    }
}
