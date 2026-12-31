package vn.botnhacviec.newswatch.service.impl;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.NewsItem;
import vn.botnhacviec.newswatch.dto.Score;
import vn.botnhacviec.newswatch.dto.SeenTitle;
import vn.botnhacviec.newswatch.dto.StoryArticle;
import vn.botnhacviec.newswatch.utils.NewsReader;
import vn.botnhacviec.newswatch.utils.NewsScorer;
import vn.botnhacviec.newswatch.utils.TitleIndex;

import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.zip.GZIPOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Đọc từng dạng nguồn, chấm điểm, gộp tin và soát tóm tắt. Mẫu lấy từ trang thật ngày 30/12/2026. */
class NewsTextTest {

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
    void newsSitemapGivesTitlesAndKeepsOnlyTheSections() throws Exception {
        String item = "<url><loc> https://dantri.com.vn/%s/a.htm </loc><news:news><news:publication_date>2026-12-30T18:43+07:00</news:publication_date>"
                + "<news:title>Tin &quot;%s&quot;</news:title></news:news></url>";
        var items = NewsReader.read(NewsSource.DAN_TRI, bytes("<urlset xmlns:news=\"n\">" + item.formatted("the-gioi", "một") + item.formatted("giai-tri", "hai") + "</urlset>"));
        assertThat(items).containsExactly(new NewsItem("https://dantri.com.vn/the-gioi/a.htm", "Tin \"một\"", null, Instant.parse("2026-12-30T11:43:00Z")));
        assertThat(NewsReader.read(NewsSource.DAN_TRI_TECH, bytes("<urlset>" + item.formatted("the-gioi", "một") + "</urlset>"))).as("chuyên mục trống").isEmpty();
        assertThatThrownBy(() -> NewsReader.read(NewsSource.DAN_TRI, bytes("<html></html>"))).isInstanceOf(IllegalArgumentException.class);
    }

    private static boolean breaking(String... titles) {
        var articles = Arrays.stream(titles).map(t -> article(NewsSource.VOV, t, 0)).toList();
        return NewsScorer.score(NewsTopic.POLITICS, articles, event -> false).breaking();
    }

    @Test
    void reportsOfAnEventAreNewsCommentsOnItAreNot() {
        assertThat(breaking("Mỹ tập kích vào Cuba")).isTrue();
        assertThat(breaking("Tổng thống Trump: Mỹ đã tấn công Cuba", "Mỹ tập kích vào Cuba", "Cuba lên án cuộc tập kích của Mỹ")).isTrue();
        assertThat(breaking("Cuba cắt đứt quan hệ ngoại giao với Mỹ sau cuộc tấn công của Washington")).isTrue();
        assertThat(breaking("Russia fires missiles on Kyiv, hours before New Year truce")).isTrue();
        assertThat(breaking("US strikes Havana hours after Díaz-Canel speech")).isTrue();
        assertThat(breaking("Trung Quốc: Tấn công Cuba có thể đe dọa hòa bình khu vực")).isFalse();
        assertThat(breaking("Tổng thống Nga điện đàm với Chủ tịch Cuba sau vụ Mỹ tập kích")).isFalse();
        assertThat(breaking("Hội đồng Bảo an họp khẩn về vụ Mỹ không kích Cuba")).isFalse();
        assertThat(breaking("Trump faces mounting questions over Cuba strikes")).isFalse();
        assertThat(breaking("Giữ nghiêm kỷ luật, kỷ cương trong toàn quân")).isFalse();
        assertThat(breaking("Đồng Nai bầu bổ sung Ủy ban nhân dân")).as("ban trong ủy ban").isFalse();
        assertThat(score(NewsSource.VOV, "Can thiệp quân sự vào Venezuela").tag()).isNotEqualTo(NewsTag.SOFT);
        assertThat(score(NewsSource.DW, "Can Africa build its own humanoid robots").tag()).isEqualTo(NewsTag.SOFT);
        assertThat(breaking("Ủy ban Kiểm tra Trung ương kỷ luật cán bộ vi phạm rất nghiêm trọng")).isTrue();
    }

    @Test
    void papersNamingOneEventDifferentlyAreJoined() {
        assertThat(joined(NewsTopic.POLITICS, "Mỹ tập kích vào Cuba", "Tổng thống Trump: Mỹ đã tấn công Cuba")).isTrue();
        assertThat(joined(NewsTopic.POLITICS, "Mỹ tập kích vào Cuba", "US strikes Havana, Trump says")).isTrue();
        assertThat(joined(NewsTopic.POLITICS, "Ủy ban Kiểm tra Trung ương kỷ luật cán bộ vi phạm rất nghiêm trọng", "Ủy ban kiểm tra Trung ương khai trừ ra khỏi Đảng 1 cá nhân")).isTrue();
        assertThat(joined(NewsTopic.POLITICS, "Mỹ tập kích vào Cuba", "Israel không kích Lebanon")).isFalse();
        assertThat(joined(NewsTopic.POLITICS, "Mỹ tập kích vào Cuba", "With Trump criticism, US chip bill strikes nerves in China and Taiwan")).isFalse();
        assertThat(joined(NewsTopic.POLITICS, "Đà Nẵng công bố quyết định bổ nhiệm cán bộ", "An Giang công bố quyết định bổ nhiệm cán bộ")).isFalse();
        assertThat(joined(NewsTopic.POLITICS, "Nguyễn Đức Kiên thăm Mỹ Đình", "Đức tấn công Mỹ")).isFalse();
    }

    @Test
    void politicalWordsInOtherFieldsAreNotPolitics() {
        assertThat(NewsScorer.onTopic(NewsSource.TUOI_TRE, "Hai bộ trưởng từ chức trong ba tháng")).isTrue();
        assertThat(NewsScorer.onTopic(NewsSource.TUOI_TRE, "HLV tuyển Guinea từ chức vì nhiều tháng không được trả lương")).isFalse();
        assertThat(NewsScorer.onTopic(NewsSource.TUOI_TRE, "Xe tải lật trên cao tốc")).isFalse();
        assertThat(NewsScorer.onTopic(NewsSource.AL_JAZEERA, "Bryson DeChambeau forfeits bankruptcy claims against troubled LIV Golf")).isFalse();
        assertThat(NewsScorer.onTopic(NewsSource.AL_JAZEERA, "Israel considers 427 new settlement homes in occupied West Bank")).isTrue();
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

    @Test
    void readsTheDatesOfEveryPaper() throws Exception {
        for (String date : List.of("Wed, 30 Dec 2026 16:35:00 +0700", "Wed, 30 Dec 26 16:35:00 +0700", "Wed, 30 Dec 2026 16:35:00 +07:00", "Wed, 30 Dec 2026 16:35:00 GMT+7",
                "12/30/2026 4:35:00 PM", "12/30/2026 4:35:00\u202FPM", "2026-12-30T09:35:00Z", "2026-12-30T16:35:00+07:00", "Wed, 30 Dec 2026 09:35:00 GMT")) {
            var items = NewsReader.read(NewsSource.VNEXPRESS_WORLD, bytes("<rss><channel><item><title>Tin</title><link>https://tuoitre.vn/a.htm</link><pubDate>" + date
                    + "</pubDate></item></channel></rss>"));
            assertThat(items.getFirst().at()).as(date).isEqualTo(Instant.parse("2026-12-30T09:35:00Z"));
        }
        var dw = NewsReader.read(NewsSource.DW, bytes("<rdf:RDF xmlns:rdf=\"r\" xmlns:dc=\"d\"><item rdf:about=\"x\"><title>News</title><link>https://www.dw.com/a</link>"
                + "<dc:date>2026-12-30T09:35:00Z</dc:date></item></rdf:RDF>"));
        assertThat(dw.getFirst().at()).isEqualTo(Instant.parse("2026-12-30T09:35:00Z"));
    }

    private static StoryArticle article(NewsSource source, String title, int minute) {
        return new StoryArticle(1, 1, source, "https://a.vn/x", title, 0, minute * 60L);
    }

    private static Score score(NewsSource source, String title) {
        return NewsScorer.score(source.topic(), List.of(article(source, title, 0)), event -> false);
    }

    private static int points(NewsSource source, String title) {
        return score(source, title).points();
    }

    @Test
    void releasesByLabsAreBigGuidesAreNot() {
        assertThat(points(NewsSource.OPENAI, "Introducing GPT-6")).isGreaterThanOrEqualTo(5);
        assertThat(points(NewsSource.ANTHROPIC, "Claude Opus 9")).isGreaterThanOrEqualTo(5);
        assertThat(points(NewsSource.OPENAI, "Hebbia gets the right answer in 40% fewer steps with GPT-6.3")).isLessThan(5);
        assertThat(NewsScorer.onTopic(NewsSource.HACKER_NEWS, "Windows 3.1 ported to WebAssembly")).isFalse();
        assertThat(points(NewsSource.QWEN, "Qwen-Image-3.5: From Generation to the 100th Edit")).isGreaterThanOrEqualTo(5);
        assertThat(points(NewsSource.OPENAI, "How Acme uses ChatGPT to answer customers")).isLessThan(1);
        assertThat(points(NewsSource.HUGGING_FACE, "Adding segmentation and pointing to vLLM")).isLessThan(4);
        assertThat(points(NewsSource.OPENAI, "An update on our approach to safety cases")).isLessThan(5);
        assertThat(points(NewsSource.DAN_TRI_TECH, "Trợ thủ chăm sóc quần áo, thêm cảm hứng cho không gian sống")).isZero();
        assertThat(points(NewsSource.TECHCRUNCH, "OpenAI launches a new browser")).isBetween(1, 4);
        assertThat(score(NewsSource.TECHCRUNCH, "Nvidia acquires a chip startup").tag()).isEqualTo(NewsTag.DEAL);
    }

    private static boolean joined(NewsTopic topic, String one, String two) {
        var source = topic == NewsTopic.AI ? NewsSource.VERGE : NewsSource.VOV;
        return new TitleIndex(topic, List.of(new SeenTitle(1, source, one, 0))).storyOf(two, 3600).isPresent();
    }

    @Test
    void sameModelIsOneStoryDifferentModelsAreNot() {
        assertThat(joined(NewsTopic.AI, "Introducing GPT-6", "OpenAI launches GPT-6, its new flagship model")).isTrue();
        assertThat(joined(NewsTopic.AI, "Introducing GPT-6", "OpenAI: GPT-6")).isTrue();
        assertThat(joined(NewsTopic.AI, "Introducing GPT-6", "OpenAI ra mắt GPT-6 với khả năng suy luận mới")).isTrue();
        assertThat(joined(NewsTopic.AI, "Introducing GPT-6.2 Cyber", "OpenAI: GPT-6.2")).isFalse();
        assertThat(joined(NewsTopic.AI, "Introducing GPT-6", "OpenAI sued over GPT-6 training data")).isFalse();
        assertThat(joined(NewsTopic.AI, "Introducing Claude Opus 5.5", "Introducing Claude Opus 5.6")).isFalse();
        assertThat(joined(NewsTopic.AI, "Google sued over Gemini training data", "Google adds Gemini to Chrome")).isFalse();
    }

    @Test
    void anUnusualPairOfCompaniesIsOneStoryInAnyLanguage() {
        String english = "Elon Musk's SpaceXSI reportedly trained Grok on Claude's answers", vietnamese = "Tỷ phú Elon Musk lên tiếng về việc sử dụng AI của Anthropic để huấn luyện Grok";
        assertThat(joined(NewsTopic.AI, english, vietnamese)).isTrue();
        assertThat(joined(NewsTopic.AI, "SpaceX bị cáo buộc bí mật dùng AI Claude để huấn luyện Grok", "SpaceX bị tố 'mượn' AI đối thủ huấn luyện Grok, tỉ phú Elon Musk phản pháo gì?")).isTrue();
        assertThat(joined(NewsTopic.AI, "ChatGPT, Gemini và Claude bị cảnh báo vì sẵn sàng thay đổi lời khuyên y tế", "GPT-6.3 đấu cờ với Claude Fable 5.2: cái kết bất ngờ")).isFalse();
        // Cặp này hôm trước đã đứng cạnh nhau trong một bài khác, nên không còn là dấu hiệu riêng của một chuyện
        var index = new TitleIndex(NewsTopic.AI, List.of(new SeenTitle(0, NewsSource.VERGE, "Popular to-do app now works with ChatGPT and Claude", 0),
                new SeenTitle(1, NewsSource.VERGE, "OpenAI and Anthropic share a stage in Paris", 7200)));
        assertThat(index.storyOf("Chuyên gia chê cả ChatGPT lẫn Claude khi làm thơ", 10800)).isEmpty();
        assertThat(joined(NewsTopic.POLITICS, "Nga cáo buộc Ukraine phá hoại đường ống dẫn khí", "Ukraine cáo buộc Nga bắt cóc trẻ em")).as("chính trị thì ngày nào cũng tố nhau").isFalse();
    }

    @Test
    void threePapersOnABigCompanyAreEnoughForAi() {
        String[] titles = {"Google thử giao diện khác cho trợ lý", "Google đổi giao diện trợ lý", "Trợ lý của Google có giao diện mới"};
        var same = List.of(article(NewsSource.GENK, titles[0], 0), article(NewsSource.DAN_TRI_TECH, titles[1], 5 * 60), article(NewsSource.TECHCRUNCH, titles[2], 11 * 60));
        assertThat(NewsScorer.score(NewsTopic.AI, same, event -> false).points()).isGreaterThanOrEqualTo(5);
        assertThat(NewsScorer.score(NewsTopic.AI, same.subList(0, 2), event -> false).points()).isLessThan(5);
        var late = List.of(same.get(0), same.get(1), article(NewsSource.TECHCRUNCH, titles[2], 18 * 60));
        assertThat(NewsScorer.score(NewsTopic.AI, late, event -> false).points()).as("rải rác cả ngày thì không phải tin nóng").isLessThan(5);
    }

    @Test
    void summaryWithInventedNumbersIsDropped() {
        assertThat(NewsSummarizerImpl.numbersKnown("Rẻ hơn 50% và có 2 bản", "The model is 50% cheaper and ships in 2 sizes")).isTrue();
        assertThat(NewsSummarizerImpl.numbersKnown("Rẻ hơn 70%", "The model is 50% cheaper")).isFalse();
    }
}
