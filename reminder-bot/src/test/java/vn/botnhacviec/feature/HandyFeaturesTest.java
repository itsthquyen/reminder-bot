package vn.botnhacviec.feature;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.calendarfeed.service.CalendarFeedService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FakePrices;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

/** Đường dẫn lịch, theo dõi giá, chỗ để đồ. */
class HandyFeaturesTest extends FlowTestBase {

    private static final Instant START = Instant.parse("2026-12-16T03:00:00Z");
    private static final Pattern LINK = Pattern.compile("https://bot\\.example\\.com/lich/(le/)?([\\w-]+)\\.ics");

    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    @Autowired private FeatureTickJob features;
    @Autowired private CalendarFeedService feeds;
    @Autowired private JdbcTemplate db;
    @Autowired @Qualifier("fakeRates") private FakePrices rates;

    @AfterEach
    void normalPrices() {
        rates.broken = false;
        rates.sell.put(PriceItem.USD, new BigDecimal(26_300));
        db.update("delete from price_history");
        db.update("delete from price_watch");
    }

    private String chat() {
        clock.set(START);
        return UUID.randomUUID().toString();
    }

    private String say(String chat, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    private List<String> sentAt(String chat, String local) {
        int before = telegram.sent.size();
        clock.set(Instant.parse(local + ":05Z").minusSeconds(7 * 3600));
        features.tick();
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(chat)).map(s -> s.message().text()).toList();
    }

    private static String token(String reply) {
        var link = LINK.matcher(reply);
        assertThat(link.find()).as(reply).isTrue();
        return link.group(2);
    }

    private static long events(String calendar) {
        return calendar.lines().filter("BEGIN:VEVENT"::equals).count();
    }

    @Test
    void calendarFeedShowsEveryKindOfReminder() {
        String chat = chat();
        say(chat, "nhắc mình 7h mai họp giao ban, mang theo máy tính");
        say(chat, "nhắc mình 8h thứ 2 hàng tuần nộp báo cáo");
        say(chat, "rằm hàng tháng nhắc mình 6h thắp hương");
        String token = token(say(chat, "cho mình đường dẫn lịch"));
        String calendar = feeds.read(token).orElseThrow();
        assertThat(calendar).startsWith("BEGIN:VCALENDAR\r\n").endsWith("END:VCALENDAR\r\n").contains("DTSTART:20261217T000000Z", "SUMMARY:Họp giao ban\\, mang theo máy tính");
        assertThat(calendar).as("báo cáo thứ Hai tuần tới, 8h giờ Việt Nam").contains("DTSTART:20261221T010000Z");
        assertThat(calendar).as("rằm tháng Mười một âm là 23/12/2026").contains("DTSTART:20261222T230000Z");
        assertThat(events(calendar)).as("1 lần + khoảng 52 tuần + 12 hoặc 13 lần rằm").isBetween(63L, 67L);
        assertThat(Arrays.stream(calendar.split("\r\n")).allMatch(l -> l.getBytes(UTF_8).length <= 75)).as("dòng dài phải gấp lại").isTrue();
        assertThat(feeds.read(token).orElseThrow().lines().filter(l -> l.startsWith("UID:")).toList()).as("mã sự kiện giữ nguyên để máy không tạo trùng")
                .isEqualTo(calendar.lines().filter(l -> l.startsWith("UID:")).toList());
    }

    @Test
    void calendarLinkCanHideAndBeRevoked() {
        String chat = chat();
        say(chat, "nhắc mình 7h mai khám bệnh");
        String token = token(say(chat, "cho mình đường dẫn lịch"));
        say(chat, "chỉ hiện chữ bận thôi, đừng hiện nội dung");
        assertThat(feeds.read(token).orElseThrow()).contains("SUMMARY:Bận").doesNotContain("bệnh");
        String fresh = token(say(chat, "lộ link rồi, đổi cái khác"));
        assertThat(feeds.read(token)).as("đường dẫn cũ hết dùng").isEmpty();
        assertThat(feeds.read(fresh)).isPresent();
        say(chat, "tắt nối lịch đi");
        assertThat(feeds.read(fresh)).isEmpty();
        assertThat(feeds.read("khong-co-that")).isEmpty();
    }

    @Test
    void singleReminderLinkExpiresAndCannotBeForged() {
        String chat = chat();
        say(chat, "nhắc mình 7h mai họp giao ban");
        say(chat, "nhắc mình 9h mai đón khách");
        String token = token(say(chat, "thêm vào lịch điện thoại luôn"));
        assertThat(feeds.readOnce(token).orElseThrow()).contains("Đón khách").doesNotContain("giao ban");
        assertThat(feeds.readOnce(token.substring(0, token.length() - 2) + "AA")).isEmpty();
        clock.set(START.plusSeconds(25 * 3600));
        assertThat(feeds.readOnce(token)).as("quá một ngày").isEmpty();
    }

    @Test
    void priceAlertFiresOncePerCrossing() {
        String chat = chat();
        say(chat, "theo dõi đô giúp mình");
        assertThat(say(chat, "lên trên 27 nghìn thì báo")).contains("27.000 đ");
        assertThat(sentAt(chat, "2026-12-16T12:00")).isEmpty();
        rates.sell.put(PriceItem.USD, new BigDecimal(27_100));
        assertThat(sentAt(chat, "2026-12-16T13:00")).singleElement().asString().contains("27.100 đ", "27.000 đ");
        assertThat(sentAt(chat, "2026-12-16T14:00")).as("vẫn ở trên thì không báo lại").isEmpty();
        assertThat(sentAt(chat, "2026-12-17T07:01")).singleElement().asString().contains("Giá sáng nay", "Đô la Mỹ");
        assertThat(sentAt(chat, "2026-12-17T07:10")).isEmpty();
    }

    @Test
    void neverShowsStaleOrAbsurdPrices() {
        String chat = chat();
        assertThat(say(chat, "tỷ giá đô hôm nay")).contains("26.300 đ");
        clock.set(START.plusSeconds(3600));
        rates.broken = true;
        assertThat(say(chat, "tỷ giá đô hôm nay")).as("nguồn lỗi thì nói thật").contains("không trả lời").doesNotContain("26.300");
        rates.broken = false;
        rates.sell.put(PriceItem.USD, new BigDecimal(2_630));
        clock.set(START.plusSeconds(24 * 3600));
        assertThat(say(chat, "tỷ giá đô hôm nay")).as("giá tụt mười lần là số liệu hỏng").doesNotContain("2.630");
    }

    @Test
    void movingAThingUpdatesItsNote() {
        String chat = chat();
        say(chat, "hộ chiếu để ở ngăn kéo thứ hai");
        say(chat, "giờ chuyển sang két sắt rồi");
        assertThat(say(chat, "passport của mình đâu rồi")).contains("két sắt").doesNotContain("ngăn kéo");
        assertThat(say(chat, "trước đây để ở đâu")).contains("ngăn kéo thứ hai");
        assertThat(db.queryForObject("select count(*) from note where user_id=(select user_id from channel_account where external_user_id=?)", Long.class, chat)).as("vẫn chỉ một ghi chú").isEqualTo(1);
    }
}
