package vn.botnhacviec.daily;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.daily.repository.impl.DailyInfoRepositoryImpl;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.daily.service.impl.DailyInfoServiceImpl;
import vn.botnhacviec.daily.utils.NewsFeedParser;
import vn.botnhacviec.support.MutableClock;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DailyInfoTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String WEATHER = "{\"current\":{\"temperature_2m\":15.5},\"daily\":{\"weather_code\":[61],"
            + "\"temperature_2m_min\":[10.7],\"temperature_2m_max\":[18.9],\"precipitation_probability_max\":[80]}}";
    private static final String NEWS = "\uFEFF<?xml version=\"1.0\" encoding=\"UTF-8\"?><rss><channel><item><title>Tin một</title>"
            + "<link>https://dantri.com.vn/a.htm</link></item><item><title>Link lạ</title><link>javascript:alert(1)</link></item></channel></rss>";

    private final JdbcTemplate db;
    private final MockRestServiceServer server;
    private final DailyInfoService info;

    DailyInfoTest() {
        db = new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:daily-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", ""));
        db.execute("create table app_user(id bigint primary key, place_name varchar(120), place_lat double precision, place_lon double precision)");
        db.update("insert into app_user(id) values(1)");
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        var clock = new MutableClock(Instant.parse("2026-12-22T00:00:00Z"));
        info = new DailyInfoServiceImpl(builder.build(), new DailyInfoRepositoryImpl(db), new TimeProvider(clock), true,
                "https://weather.test/f", "https://geo.test/s", "https://news.test/rss");
    }

    @Test
    void morningShowsWeatherAndHeadlines() {
        server.expect(requestTo(containsString("latitude=21.0285"))).andRespond(withSuccess(WEATHER, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://news.test/rss"))
                .andRespond(withSuccess(NEWS.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_XML));
        String text = info.morning(1, ZONE, true);
        assertThat(text).contains("Hà Nội", "có mưa", "Bây giờ 16°C", "11°C đến 19°C", "Khả năng mưa 80%", "áo mưa",
                "Tin một", "https://dantri.com.vn/a.htm").doesNotContain("javascript:");
        // Lần sau trong 20 phút lấy từ bộ nhớ đệm, không gọi lại
        assertThat(info.morning(1, ZONE, true)).isEqualTo(text);
        server.verify();
    }

    @Test
    void choosingAPlaceIsRemembered() {
        server.expect(requestTo(containsString("geo.test"))).andRespond(withSuccess(
                "{\"results\":[{\"name\":\"Đà Nẵng\",\"latitude\":16.06,\"longitude\":108.22,\"country_code\":\"VN\"}]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("latitude=16.06"))).andRespond(withSuccess(WEATHER, MediaType.APPLICATION_JSON));
        assertThat(info.reply(1, ZONE, "/thoitiet Đà Nẵng").orElseThrow()).contains("Đã chọn Đà Nẵng");
        assertThat(db.queryForObject("select place_name from app_user where id=1", String.class)).isEqualTo("Đà Nẵng");
        assertThat(info.reply(1, ZONE, "thời tiết hôm nay thế nào?").orElseThrow()).contains("Đà Nẵng");
    }

    @Test
    void sourceFailureLeavesTheBriefingAlone() {
        server.expect(requestTo(containsString("weather.test"))).andRespond(withServerError());
        server.expect(requestTo("https://news.test/rss")).andRespond(withServerError());
        assertThat(info.morning(1, ZONE, true)).isEmpty();
    }

    @Test
    void ordinaryMessagesAreLeftToOtherFeatures() {
        for (String text : new String[]{"ghi: thời tiết hôm nay đẹp", "mai 8h xem tin tức", "ăn sáng 35k",
                "hôm nay trời nóng quá", "nhắc tôi xem thời tiết"})
            assertThat(info.reply(1, ZONE, text)).as(text).isEmpty();
    }

    @Test
    void topicNewsUsesItsOwnFeed() {
        RestClient.Builder builder = RestClient.builder();
        var feeds = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        var real = new DailyInfoServiceImpl(builder.build(), new DailyInfoRepositoryImpl(db), new TimeProvider(new MutableClock(Instant.parse("2026-12-22T00:00:00Z"))), true,
                "https://weather.test/f", "https://geo.test/s", "https://dantri.test/rss/home.rss");
        feeds.expect(requestTo("https://dantri.test/rss/the-thao.rss")).andRespond(withSuccess(NEWS.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_XML));
        feeds.expect(requestTo("https://dantri.test/rss/home.rss")).andRespond(withSuccess(NEWS.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_XML));
        assertThat(real.reply(1, ZONE, "tin thể thao hôm nay").orElseThrow()).contains("Tin thể thao", "Tin một");
        assertThat(real.reply(1, ZONE, "có bất kỳ tin tức gì mới không").orElseThrow()).contains("Tin mới", "Tin một");
        feeds.verify();
    }

    @Test
    void forecastBeyondSevenDaysIsNotGuessed() {
        assertThat(info.reply(1, ZONE, "thời tiết ngày 15/1 thế nào?").orElseThrow()).contains("7 ngày tới", "28/12");
    }

    @Test
    void clothesQuestionsMeanWeatherButShoppingDoesNot() {
        server.expect(requestTo(containsString("latitude=21.0285"))).andRespond(withSuccess(WEATHER, MediaType.APPLICATION_JSON));
        assertThat(info.reply(1, ZONE, "nay có cần mang áo khoác không").orElseThrow()).contains("Hà Nội", "16°C");
        for (String text : new String[]{"có nên mua áo khoác không", "mua áo khoác 300k", "giảm nhiệt độ máy lạnh", "nhiệt độ tủ lạnh bao nhiêu"})
            assertThat(info.reply(1, ZONE, text)).as(text).isEmpty();
    }

    @Test
    void feedWithDoctypeIsRejected() {
        String evil = "<?xml version=\"1.0\"?><!DOCTYPE rss [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><rss/>";
        assertThatThrownBy(() -> NewsFeedParser.parse(evil.getBytes(StandardCharsets.UTF_8))).hasMessageContaining("DOCTYPE");
    }
}
