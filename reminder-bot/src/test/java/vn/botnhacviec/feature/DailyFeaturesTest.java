package vn.botnhacviec.feature;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.transferqr.utils.QrImage;
import vn.botnhacviec.transferqr.utils.VietQr;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;

import static org.assertj.core.api.Assertions.assertThat;

/** Phần tự chạy theo giờ của các tính năng dùng hằng ngày: gửi đúng lúc, đúng số lần, tự dừng. */
class DailyFeaturesTest extends FlowTestBase {

    /** 10:00 thứ Tư 16/12/2026 giờ Việt Nam. */
    private static final Instant START = Instant.parse("2026-12-16T03:00:00Z");

    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    @Autowired private ReminderDispatchJob reminders;
    @Autowired private FeatureTickJob features;
    @Autowired private JdbcTemplate db;

    private String chat() {
        clock.set(START);
        return UUID.randomUUID().toString();
    }

    private String say(String chat, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    private List<String> sentAt(String chat, String time) {
        int before = telegram.sent.size();
        clock.set(Instant.parse(time));
        reminders.tick();
        features.tick();
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(chat)).map(s -> s.message().text()).toList();
    }

    @Test
    void keepsRemindingUntilDoneThenStops() {
        String chat = chat();
        say(chat, "nhắc dai nộp báo cáo 11h, 15 phút một lần, tối đa 2 lần");
        assertThat(sentAt(chat, "2026-12-16T04:00:05Z")).hasSize(1);
        assertThat(sentAt(chat, "2026-12-16T04:10:00Z")).isEmpty();
        assertThat(sentAt(chat, "2026-12-16T04:15:10Z")).singleElement().asString().contains("báo cáo");
        assertThat(sentAt(chat, "2026-12-16T04:15:20Z")).as("không gửi hai lần cho một lượt").isEmpty();
        say(chat, "xong rồi");
        assertThat(sentAt(chat, "2026-12-16T04:31:00Z")).isEmpty();
    }

    @Test
    void staysQuietAtNight() {
        String chat = chat();
        assertThat(say(chat, "nhắc dai khóa cửa 21h50 mỗi 20 phút")).contains("20 phút");
        assertThat(db.queryForObject("select recurrence from reminder where user_id=(select user_id from channel_account where external_user_id=?)", String.class, chat))
                .as("mỗi 20 phút là cách nhắc lại, không phải lịch lặp").isNull();
        assertThat(sentAt(chat, "2026-12-16T14:50:05Z")).hasSize(1);
        assertThat(sentAt(chat, "2026-12-16T15:10:10Z")).as("22h10 là giờ yên lặng").isEmpty();
        assertThat(sentAt(chat, "2026-12-17T00:01:00Z")).as("7h sáng nhắc tiếp").hasSize(1);
    }

    @Test
    void sendsTheWeeklyReportOnce() {
        String chat = chat();
        say(chat, "ăn phở 50k");
        say(chat, "bật tổng kết tuần");
        assertThat(sentAt(chat, "2026-12-19T13:00:30Z")).as("thứ Bảy chưa gửi").isEmpty();
        assertThat(sentAt(chat, "2026-12-20T13:00:30Z")).singleElement().asString().contains("Tổng kết tuần", "50.000 đ");
        assertThat(sentAt(chat, "2026-12-20T13:01:30Z")).isEmpty();
        assertThat(sentAt(chat, "2026-12-27T17:30:00Z")).as("quá giờ gửi hai tiếng thì bỏ").isEmpty();
    }

    @Test
    void budgetWarningFollowsTheChosenLevel() {
        String chat = chat();
        say(chat, "đặt ngân sách ăn uống 1tr");
        say(chat, "đồng ý");
        say(chat, "50% thì báo mình");
        say(chat, "báo một lần thôi, đừng nhắn hoài");
        assertThat(say(chat, "ăn lẩu 400k")).doesNotContain("Hạn mức");
        assertThat(say(chat, "ăn phở 150k")).contains("Hạn mức");
        assertThat(say(chat, "ăn bún 50k")).as("mức này đã báo rồi").doesNotContain("Hạn mức");
        assertThat(say(chat, "ăn tối 500k")).as("vừa vượt hạn mức").contains("Vượt");
    }

    @Test
    void countsPillsAndFinishesTheCourse() {
        String chat = chat();
        say(chat, "kháng sinh ngày 2 lần 8h và 20h, còn 6 viên");
        say(chat, "uống trong 2 ngày thôi");
        assertThat(sentAt(chat, "2026-12-16T13:00:05Z")).singleElement().asString().contains("kháng sinh");
        assertThat(say(chat, "uống rồi")).contains("Đã ghi", "chỉ còn đủ khoảng 2 ngày");
        assertThat(say(chat, "còn mấy viên")).contains("còn 5 viên");
        assertThat(sentAt(chat, "2026-12-17T17:01:00Z")).as("sang ngày thứ ba thì dừng").anyMatch(t -> t.contains("Đã hết đợt uống"));
        assertThat(sentAt(chat, "2026-12-18T01:00:05Z")).isEmpty();
    }

    @Test
    void qrCodeCanBeReadBack() throws Exception {
        String chat = chat();
        say(chat, "lưu số tài khoản của mình để tạo mã QR");
        say(chat, "Vietcombank 0123456789");
        say(chat, "đúng rồi");
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", "tạo mã QR 50k tiền ăn trưa"));
        var photo = telegram.photosTo(chat).getLast();
        assertThat(photo.caption()).contains("50.000 đ", "Vietcombank", "0123456789");
        assertThat(read(photo.backup())).isEqualTo(VietQr.payload("970436", "0123456789", 50_000, "tiền ăn trưa"));
        assertThat(db.queryForObject("select account_enc from bank_profile where user_id=(select user_id from channel_account where external_user_id=?)", String.class, chat))
                .as("số tài khoản phải được mã hóa").doesNotContain("0123456789");
    }

    @Test
    void vietQrPayloadFollowsTheStandard() throws Exception {
        String payload = VietQr.payload("970436", "0123456789", 50_000, "Tiền ăn!");
        assertThat(payload).startsWith("00020101021238540010A00000072701240006970436011001234567890208QRIBFTTA5303704540550000" + "5802VN62110807tien an6304");
        assertThat(payload.substring(payload.length() - 4)).isEqualTo("%04X".formatted(crc(payload.substring(0, payload.length() - 4))));
        assertThat(crc("123456789")).as("giá trị kiểm tra chuẩn của CRC-16/CCITT-FALSE").isEqualTo(0x29B1);
        assertThat(VietQr.payload("970436", "0123456789", 0, null)).contains("010211").doesNotContain("5405");
        assertThat(read(QrImage.png(payload, 600))).isEqualTo(payload);
    }

    private static String read(byte[] png) throws Exception {
        var image = ImageIO.read(new ByteArrayInputStream(png));
        int w = image.getWidth();
        int h = image.getHeight();
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w, h, image.getRGB(0, 0, w, h, null, 0, w))))).getText();
    }

    private static int crc(String text) {
        int crc = 0xFFFF;
        for (char c : text.toCharArray()) for (int i = 7; i >= 0; i--) {
            boolean bit = (c >> i & 1) == 1;
            boolean top = (crc >> 15 & 1) == 1;
            crc = crc << 1 & 0xFFFF;
            if (bit ^ top) crc ^= 0x1021;
        }
        return crc;
    }
}
