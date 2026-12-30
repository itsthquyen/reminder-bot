package vn.botnhacviec.ainews.service.impl;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.NewsItem;
import vn.botnhacviec.ainews.utils.NewsReader;
import vn.botnhacviec.ainews.utils.NewsScorer;
import vn.botnhacviec.ainews.utils.StoryMatcher;

import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.zip.GZIPOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Đọc từng dạng nguồn, chấm điểm, gộp tin và soát tóm tắt. Mẫu lấy từ trang thật ngày 30/12/2026. */
class AiNewsTextTest {

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void readsAtomWithHtmlTitlesAndPicksTheArticleLink() throws Exception {
        var items = NewsReader.read(NewsSource.VERGE, bytes("""
                <feed xmlns="http://www.w3.org/2005/Atom"><entry><title type="html"><![CDATA[Meta&#8217;s AI <b>chief</b>]]></title>
                <link rel="replies" href="https://www.theverge.com/x#c"/><link rel="alternate" href="https://www.theverge.com/x"/>
                <updated>2026-12-29T18:02:50-05:00</updated><published>2026-12-29T17:44:41-05:00</published></entry></feed>"""));
        assertThat(items).containsExactly(new NewsItem("https://www.theverge.com/x", "Meta’s AI chief", "", Instant.parse("2026-12-29T22:44:41Z")));
    }

    @Test
    void readsTheOddTimeZoneOfGenk() throws Exception {
        var items = NewsReader.read(NewsSource.GENK, bytes("<rss><channel><item><title>Tin</title><link>https://genk.vn/a.chn</link>"
                + "<pubDate>Wed, 30 Dec 2026 15:57:00 +07</pubDate></item></channel></rss>"));
        assertThat(items.getFirst().at()).isEqualTo(Instant.parse("2026-12-30T08:57:00Z"));
    }

    @Test
    void sitemapKeepsOnlyNewsArticles() throws Exception {
        var items = NewsReader.read(NewsSource.XAI, bytes("<urlset><url><loc>https://spacexsi.com/news</loc></url><url><loc>https://spacexsi.com/news/grok-4-7</loc>"
                + "<lastmod>2026-10-22T00:00:00.000Z</lastmod></url><url><loc>https://evil.example/news/x</loc></url></urlset>"));
        assertThat(items).extracting(NewsItem::link).containsExactly("https://spacexsi.com/news/grok-4-7");
    }

    @Test
    void readsHackerNews() throws Exception {
        var items = NewsReader.read(NewsSource.HACKER_NEWS, bytes("{\"hits\":[{\"title\":\"Ask HN: Claude?\",\"url\":null,\"objectID\":\"42\","
                + "\"created_at\":\"2026-12-29T14:16:35Z\"}]}"));
        assertThat(items).containsExactly(new NewsItem("https://news.ycombinator.com/item?id=42", "Ask HN: Claude?", "", Instant.parse("2026-12-29T14:16:35Z")));
    }

    @Test
    void takesTitleAndDayFromTheArticlePage() {
        var item = NewsReader.page(new NewsItem("https://ai.meta.com/blog/x/", null, null, null),
                bytes("<title>Introducing Muse | AI at Meta</title><div>December 18, 2026</div>"));
        assertThat(item.title()).isEqualTo("Introducing Muse");
        assertThat(item.at()).isEqualTo(Instant.parse("2026-12-18T12:00:00Z"));
    }

    @Test
    void unpacksPagesThatComeCompressed() throws Exception {
        var packed = new ByteArrayOutputStream();
        try (var zip = new GZIPOutputStream(packed)) {
            zip.write(bytes("xin chào"));
        }
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            boolean known = "\"a\"".equals(exchange.getRequestHeaders().getFirst("If-None-Match"));
            exchange.getResponseHeaders().set("ETag", "\"a\"");
            exchange.sendResponseHeaders(known ? 304 : 200, known ? -1 : packed.size());
            if (!known) exchange.getResponseBody().write(packed.toByteArray());
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            var first = new NewsFetcherImpl().fetch(url, null, null);
            assertThat(new String(first.body(), StandardCharsets.UTF_8)).isEqualTo("xin chào");
            assertThat(new NewsFetcherImpl().fetch(url, first.etag(), null).unchanged()).isTrue();
        } finally {
            server.stop(0);
        }
    }

    @Test
    void refusesDocumentsThatTryToReadOtherFiles() {
        assertThatThrownBy(() -> NewsReader.read(NewsSource.OPENAI, bytes("<!DOCTYPE r [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><rss><channel><item><title>&x;</title>"
                + "<link>https://a.vn</link></item></channel></rss>"))).isInstanceOf(Exception.class);
    }

    private static int points(NewsSource source, String title) {
        return NewsScorer.score(source, new NewsItem("https://a.vn/x", title, "", null)).points();
    }

    @Test
    void releasesByLabsAreBigGuidesAreNot() {
        assertThat(points(NewsSource.OPENAI, "Introducing GPT-6")).isGreaterThanOrEqualTo(5);
        assertThat(points(NewsSource.ANTHROPIC, "Claude Opus 9")).isGreaterThanOrEqualTo(5);
        assertThat(points(NewsSource.OPENAI, "Hebbia gets the right answer in 40% fewer steps with GPT-6.3")).isLessThan(5);
        assertThat(NewsScorer.aboutAi(NewsSource.HACKER_NEWS, "Windows 3.1 ported to WebAssembly")).isFalse();
        assertThat(points(NewsSource.QWEN, "Qwen-Image-3.5: From Generation to the 100th Edit")).isGreaterThanOrEqualTo(5);
        assertThat(points(NewsSource.OPENAI, "How Acme uses ChatGPT to answer customers")).isLessThan(1);
        assertThat(points(NewsSource.HUGGING_FACE, "Adding segmentation and pointing to vLLM")).isLessThan(4);
        assertThat(points(NewsSource.OPENAI, "An update on our approach to safety cases")).isLessThan(5);
        assertThat(points(NewsSource.DAN_TRI, "Trợ thủ chăm sóc quần áo, thêm cảm hứng cho không gian sống")).isZero();
        assertThat(points(NewsSource.TECHCRUNCH, "OpenAI launches a new browser")).isBetween(1, 4);
        assertThat(NewsScorer.score(NewsSource.TECHCRUNCH, new NewsItem("https://a.vn", "Nvidia acquires a chip startup", "", null)).tag()).isEqualTo(NewsTag.DEAL);
    }

    @Test
    void sameStoryIsJoinedDifferentModelsAreNot() {
        assertThat(StoryMatcher.same("Introducing GPT-6", "OpenAI launches GPT-6, its new flagship model")).isTrue();
        assertThat(StoryMatcher.same("Introducing GPT-6", "OpenAI: GPT-6")).isTrue();
        assertThat(StoryMatcher.same("Introducing GPT-6.2 Cyber", "OpenAI: GPT-6.2")).isFalse();
        assertThat(StoryMatcher.same("Introducing GPT-6", "OpenAI sued over GPT-6 training data")).isFalse();
        assertThat(StoryMatcher.same("OpenAI releases GPT-6", "OpenAI launches GPT-6, its new flagship model")).isTrue();
        assertThat(StoryMatcher.same("Introducing Claude Opus 5.5", "Introducing Claude Opus 5.6")).isFalse();
        assertThat(StoryMatcher.same("Google sued over Gemini training data", "Google adds Gemini to Chrome")).isFalse();
    }

    @Test
    void summaryWithInventedNumbersIsDropped() {
        assertThat(NewsSummarizerImpl.numbersKnown("Rẻ hơn 50% và có 2 bản", "The model is 50% cheaper and ships in 2 sizes")).isTrue();
        assertThat(NewsSummarizerImpl.numbersKnown("Rẻ hơn 70%", "The model is 50% cheaper")).isFalse();
    }
}
