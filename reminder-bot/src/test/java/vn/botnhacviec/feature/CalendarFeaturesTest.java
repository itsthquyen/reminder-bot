package vn.botnhacviec.feature;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FakeForecast;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Lịch học, thời tiết, xe cộ, đếm giờ: phần tự chạy theo giờ. */
class CalendarFeaturesTest extends FlowTestBase {

    /** 10:00 thứ Tư 16/12/2026 giờ Việt Nam. */
    private static final Instant START = Instant.parse("2026-12-16T03:00:00Z");

    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    @Autowired private FeatureTickJob features;
    @Autowired private FakeForecast forecast;

    @AfterEach
    void calmSky() {
        forecast.sky = FakeForecast::mild;
    }

    private String chat() {
        clock.set(START);
        return UUID.randomUUID().toString();
    }

    private String say(String chat, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    /** Giờ Việt Nam dạng “2026-12-17T07:15”. */
    private List<String> sentAt(String chat, String local) {
        int before = telegram.sent.size();
        clock.set(Instant.parse(local + ":05Z").minusSeconds(7 * 3600));
        features.tick();
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(chat)).map(s -> s.message().text()).toList();
    }

    @Test
    void remindsBeforeClassButNotOnDaysOff() {
        String chat = chat();
        say(chat, "thời khóa biểu: Toán 5-6 7h30 phòng A2; Lý thứ 7 9h");
        assertThat(say(chat, "nhắc trước 20 phút nhé")).contains("Đã sửa");
        say(chat, "nghỉ buổi Toán thứ 6");
        assertThat(sentAt(chat, "2026-12-17T07:00")).as("Toán vẫn nhắc trước 15 phút").isEmpty();
        assertThat(sentAt(chat, "2026-12-17T07:15")).singleElement().asString().contains("Toán", "07:30", "A2");
        assertThat(sentAt(chat, "2026-12-17T07:16")).isEmpty();
        assertThat(sentAt(chat, "2026-12-18T07:20")).as("thứ 6 đã báo nghỉ").isEmpty();
        assertThat(sentAt(chat, "2026-12-19T08:40")).as("Lý nhắc trước 20 phút").singleElement().asString().contains("Lý");
        assertThat(sentAt(chat, "2026-12-24T07:15")).as("tuần sau lại có Toán").hasSize(1);
    }

    @Test
    void remindsOnlyWhenTheSkyMatches() {
        String wet = chat();
        say(wet, "mai mưa thì nhắc mình mang áo mưa");
        forecast.sky = at -> at.getHour() >= 14 && at.getHour() < 17 ? FakeForecast.rain(at, 80, 3) : FakeForecast.mild(at);
        assertThat(sentAt(wet, "2026-12-16T18:00")).isEmpty();
        assertThat(sentAt(wet, "2026-12-17T06:31")).singleElement().asString().contains("80%", "14h–17h", "mang áo mưa");
        assertThat(sentAt(wet, "2026-12-17T06:32")).isEmpty();
        assertThat(sentAt(wet, "2026-12-18T06:31")).as("chỉ dặn riêng ngày mai").isEmpty();

        String dry = chat();
        say(dry, "ngày nào trên 36 độ thì nhắc mình uống nước");
        forecast.sky = FakeForecast::mild;
        assertThat(sentAt(dry, "2026-12-17T06:31")).as("trời mát thì im lặng").isEmpty();
    }

    @Test
    void warnsAboutRainBeforeLeaving() {
        String chat = chat();
        say(chat, "mình đi làm 7h30 về 17h30, sắp mưa thì báo");
        forecast.sky = at -> at.getHour() == 17 ? FakeForecast.rain(at, 90, 8) : FakeForecast.mild(at);
        assertThat(sentAt(chat, "2026-12-17T07:05")).as("sáng không mưa").isEmpty();
        assertThat(sentAt(chat, "2026-12-17T16:50")).as("chưa tới 30 phút trước giờ về").isEmpty();
        assertThat(sentAt(chat, "2026-12-17T17:01")).singleElement().asString().contains("90%", "mưa to");
        assertThat(sentAt(chat, "2026-12-17T17:02")).isEmpty();
        say(chat, "mai nghỉ, khỏi báo");
        assertThat(sentAt(chat, "2026-12-18T17:01")).isEmpty();
    }

    @Test
    void remindsAboutPapersAndOilChange() {
        String chat = chat();
        say(chat, "đăng kiểm ô tô hết hạn 20/3/2027");
        say(chat, "nhắc trước một tháng với một tuần");
        assertThat(sentAt(chat, "2027-02-17T09:00")).isEmpty();
        assertThat(sentAt(chat, "2027-02-18T09:00")).singleElement().asString().contains("đăng kiểm".substring(1), "ô tô", "30 ngày");
        assertThat(sentAt(chat, "2027-02-19T09:00")).isEmpty();
        assertThat(sentAt(chat, "2027-03-13T09:00")).singleElement().asString().contains("7 ngày");

        String bike = chat();
        say(bike, "thay nhớt xe máy ở 12.000 km");
        assertThat(say(bike, "2.000 km nữa thay tiếp")).contains("14.000 km");
        say(bike, "tháng mình chạy tầm 900 km");
        assertThat(sentAt(bike, "2027-01-20T09:00")).as("mới đi khoảng 1.000 km").isEmpty();
        assertThat(sentAt(bike, "2027-02-16T09:00")).singleElement().asString().contains("thay nhớt", "xe máy");
        assertThat(sentAt(bike, "2027-02-20T09:00")).as("mỗi mốc chỉ nhắc một lần").isEmpty();
    }

    @Test
    void countsFocusRoundsAndRests() {
        String chat = chat();
        say(chat, "tập trung 25 phút viết báo cáo, 2 hiệp");
        assertThat(sentAt(chat, "2026-12-16T10:24")).isEmpty();
        assertThat(sentAt(chat, "2026-12-16T10:25")).singleElement().asString().contains("Hết giờ", "1/2", "Nghỉ");
        assertThat(sentAt(chat, "2026-12-16T10:31")).singleElement().asString().contains("Hết giờ nghỉ", "2/2");
        assertThat(say(chat, "tạm dừng, có khách")).contains("còn 25 phút");
        assertThat(sentAt(chat, "2026-12-16T11:30")).as("đang tạm dừng thì không báo hết giờ").isEmpty();
        say(chat, "chạy tiếp");
        assertThat(sentAt(chat, "2026-12-16T11:56")).singleElement().asString().contains("2/2");
        assertThat(say(chat, "hôm nay tập trung được bao lâu")).contains("50 phút", "2 hiệp");
    }

    @Test
    void tellsTheTimeElsewhere() {
        String chat = chat();
        assertThat(say(chat, "bây giờ ở Tokyo là mấy giờ")).contains("12:00", "sớm hơn bạn 2 giờ");
        assertThat(say(chat, "bây giờ là mấy giờ")).contains("10:00");
    }
}
