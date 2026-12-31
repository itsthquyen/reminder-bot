package vn.botnhacviec.autoledger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.bankfeed.rest.PhoneFeedController;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Từ lúc điện thoại chuyển tin ngân hàng tới lúc người dùng xem bảng buổi tối; và khoản cố định hằng tháng. */
class AutoLedgerFlowTest extends FlowTestBase {

    private static final Pattern URL = Pattern.compile("https://bot\\.example\\.com/webhook/dien-thoai/([\\w-]+)");
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired FeatureTickJob features;
    @Autowired ReminderDispatchJob reminders;
    @Autowired PhoneFeedController phone;
    @Autowired CryptoService crypto;
    @Autowired JdbcTemplate db;
    private String chat;
    private String token;

    @BeforeEach
    void setup() {
        at("2026-12-28T12:00");
        chat = UUID.randomUUID().toString();
        say("chào");
    }

    // ------------------------------------------------------------------ dụng cụ

    private void at(String local) {
        clock.set(LocalDateTime.parse(local).atZone(ZONE).toInstant());
    }

    private String say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return last().text();
    }

    private OutgoingMessage last() {
        return telegram.last(chat);
    }

    private String tap(String label) {
        var shown = last();
        String data = shown.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst()
                .orElseThrow(() -> new AssertionError("không có nút “" + label + "” dưới: " + shown)).data();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", shown.text()));
        return last().text();
    }

    private void connectPhone(boolean auto) {
        if (auto) say("bật tự ghi");
        say("nối điện thoại");
        tap("Android");
        // Địa chỉ nằm trong tệp macro bot gửi, không hiện trong khung chat
        var url = URL.matcher(new String(telegram.filesTo(chat).getLast().data(), StandardCharsets.UTF_8));
        assertThat(url.find()).isTrue();
        token = url.group(1);
        assertThat(post("thử")).isEqualTo(200);
        assertThat(last().text()).contains("Đã nối được với điện thoại");
    }

    private int post(String text) {
        return phone.receive(token, "text/plain", text.getBytes(StandardCharsets.UTF_8)).getStatusCode().value();
    }

    /** Tin báo kiểu Vietcombank. */
    private void vcb(String amount, String time, String balance, String content) {
        post("VCB Digibank Thông báo VCB Số dư TK VCB 0123456789 " + amount + " VND lúc " + time + ". Số dư " + balance + " VND. Ref " + content);
    }

    /** Tin báo kiểu Techcombank: dấu trừ đứng trước chữ VND, nội dung ở dòng cuối. */
    private void tcb(String amount, String balance, String content) {
        post("Techcombank\n" + amount + "\nTài khoản: 19033334444555\nSố dư: VND " + balance + "\n" + content);
    }

    private long user() {
        return db.queryForObject("select user_id from channel_account where external_user_id=?", Long.class, chat);
    }

    private long entries() {
        return db.queryForObject("select count(*) from spending_entry where user_id=?", Long.class, user());
    }

    private long spent() {
        return db.queryForObject("select coalesce(sum(amount),0) from spending_entry where user_id=? and is_income=false", Long.class, user());
    }

    private List<String> labels() {
        return db.queryForList("select label_enc from spending_entry where user_id=? order by id", String.class, user()).stream().map(crypto::decryptText).toList();
    }

    private int sent() {
        return telegram.to(chat).size();
    }

    // ------------------------------------------------------------------ nối điện thoại

    @Test
    void phoneAddressIsSecretAndCanBeReplaced() {
        connectPhone(false);
        assertThat(db.queryForObject("select token_hash from bank_feed_connection where user_id=? and active=true", String.class, user())).isNotEqualTo(token);
        assertThat(phone.receive("dia-chi-la", null, "x".getBytes()).getStatusCode().value()).isEqualTo(404);
        assertThat(phone.receive(token, null, null).getStatusCode().value()).as("chạy thử macro, chưa có chữ").isEqualTo(200);
        assertThat(phone.receive(token, null, new byte[20_001]).getStatusCode().value()).isEqualTo(400);
        String old = token;
        assertThat(say("đổi địa chỉ điện thoại")).contains("Địa chỉ cũ đã ngừng dùng được");
        assertThat(tap("iPhone")).contains("iOS 27", "/webhook/dien-thoai/");
        assertThat(phone.receive(old, null, "thử".getBytes(StandardCharsets.UTF_8)).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void withoutAutoModeEveryTransactionIsAsked() {
        connectPhone(false);
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "GRAB");
        assertThat(last().text()).contains("Vietcombank vừa trừ 52.000", "GRAB", "Đi lại");
        assertThat(entries()).isZero();
        tap("Ghi Đi lại");
        assertThat(spent()).isEqualTo(52_000);
    }

    @Test
    void turningAutoOnFromTheGuideKeepsTheAddressOnScreen() {
        say("nối điện thoại");
        tap("iPhone");
        var guide = last();
        assertThat(guide.buttons().getFirst().getFirst().data()).startsWith(OutgoingMessage.Button.COPY + "https://bot.example.com/webhook/dien-thoai/");
        int before = sent();
        assertThat(tap("Bật tự ghi")).contains("Đã bật tự ghi");
        assertThat(sent()).as("trả lời bằng tin mới, không đè lên hướng dẫn").isEqualTo(before + 1);
        assertThat(db.queryForObject("select bank_on from auto_ledger_setting where user_id=?", Boolean.class, user())).isTrue();
    }

    @Test
    void askingForAutoModeExplainsItFirst() {
        connectPhone(false);
        say("nối ngân hàng MB");
        assertThat(say("cho tự ghi luôn khỏi hỏi")).contains("tiền vào chỉ tự ghi khi rõ là lương");
        assertThat(tap("Bật tự ghi")).contains("Đã bật tự ghi");
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "GRAB");
        assertThat(spent()).isEqualTo(52_000);
        assertThat(say("tắt tự ghi")).contains("hỏi trước khi ghi");
    }

    // ------------------------------------------------------------------ tự ghi

    @Test
    void spendingIsRecordedQuietlyAndShownOnceInTheEvening() {
        connectPhone(true);
        int before = sent();
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "GRAB");
        tcb("- VND 45,000", "3,000,000", "HIGHLANDS COFFEE");
        features.tick();
        assertThat(sent()).as("không nhắn từng khoản").isEqualTo(before);
        assertThat(spent()).isEqualTo(97_000);
        at("2026-12-28T21:00");
        features.tick();
        assertThat(last().text()).contains("Hôm nay mình tự ghi 2 khoản · chi 97.000", "1. GRAB · 52.000", "Đi lại", "2. HIGHLANDS", "Ăn uống");
        int after = sent();
        clock.advance(Duration.ofMinutes(30));
        features.tick();
        assertThat(sent()).as("mỗi tối một bảng").isEqualTo(after);
        assertThat(tap("Đúng hết")).contains("Bạn đã xem");
    }

    @Test
    void oneTransactionReportedByTextMessageAndByAppIsRecordedOnce() {
        connectPhone(true);
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "GRAB");
        post("VCB: TK 0123456789 GD: -52,000VND 28/12/26 12:01 SD: 1,948,000VND ND: GRAB");
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "GRAB");
        assertThat(entries()).isEqualTo(1);
        clock.advance(Duration.ofMinutes(4));
        vcb("-52,000", "28-12-2026 12:05:40", "1,896,000", "GRAB");
        assertThat(entries()).as("đi hai cuốc cùng giá thì là hai khoản").isEqualTo(2);
    }

    @Test
    void typedEntryAndBankNoticeAreCountedOnce() {
        connectPhone(true);
        say("ăn trưa 52k");
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "QR COM TAM BA GHIEN");
        assertThat(labels()).hasSize(1).first().asString().containsIgnoringCase("ăn trưa");
        vcb("-30,000", "28-12-2026 15:00:10", "1,918,000", "HIGHLANDS");
        assertThat(entries()).isEqualTo(2);
        assertThat(say("cà phê 30k")).contains("trùng với", "chỉ tính một lần");
        assertThat(spent()).isEqualTo(82_000);
        assertThat(labels()).anyMatch(l -> l.toLowerCase().contains("cà phê")).noneMatch(l -> l.contains("HIGHLANDS"));
        at("2026-12-28T21:00");
        features.tick();
        assertThat(last().text()).as("khoản tự gõ không cần xem lại").doesNotContain("cà phê");
    }

    @Test
    void sameAmountForDifferentThingsIsKeptAndAsked() {
        connectPhone(true);
        say("trà sữa 50k");
        vcb("-50,000", "28-12-2026 12:01:10", "1,948,000", "PHARMACITY");
        assertThat(entries()).isEqualTo(2);
        at("2026-12-28T21:00");
        features.tick();
        assertThat(last().text()).contains("có thể trùng với", "28/12");
        tap("1");
        assertThat(tap("Đúng là trùng")).contains("Đã gộp");
        assertThat(spent()).isEqualTo(50_000);
    }

    @Test
    void moneyBetweenMyOwnAccountsIsNotSpending() {
        connectPhone(true);
        vcb("+10,000,000", "28-12-2026 12:00:10", "12,000,000", "CONG TY ABC TRA LUONG T12");
        vcb("-3,000,000", "28-12-2026 12:01:10", "9,000,000", "NGUYEN VAN AN chuyen tien");
        assertThat(spent()).isEqualTo(3_000_000);
        tcb("+ VND 3,000,000", "6,000,000", "NGUYEN VAN AN chuyen tien");
        assertThat(spent()).as("vế kia vừa tới nên rút lại").isZero();
        assertThat(labels()).as("lương vẫn còn").hasSize(1);
        tcb("+ VND 8,000,000", "14,000,000", "NGUYEN VAN AN chuyen tien");
        vcb("-8,000,000", "28-12-2026 12:03:10", "1,000,000", "NGUYEN VAN AN chuyen tien");
        clock.advance(Duration.ofMinutes(5));
        int before = sent();
        features.tick();
        assertThat(sent()).as("không hỏi tiền vào từ đâu").isEqualTo(before);
        assertThat(spent()).isZero();
        at("2026-12-28T21:00");
        features.tick();
        assertThat(last().text()).contains("Không tính là chi", "chuyển giữa hai tài khoản của bạn 3.000.000", "8.000.000");
    }

    @Test
    void cashAndSavingsAreNotSpending() {
        connectPhone(true);
        vcb("-2,000,000", "28-12-2026 12:01:10", "1,948,000", "RUT TIEN ATM");
        assertThat(entries()).isZero();
        at("2026-12-28T21:00");
        features.tick();
        assertThat(last().text()).contains("Không tính là chi: rút tiền mặt 2.000.000");
    }

    @Test
    void unclearIncomeIsAskedAndDebtIsNotGuessed() {
        connectPhone(true);
        vcb("+500,000", "28-12-2026 12:01:10", "2,448,000", "LE THI BINH chuyen tien");
        vcb("-300,000", "28-12-2026 12:02:10", "2,148,000", "TRA NO ANH NAM");
        assertThat(entries()).isZero();
        int before = sent();
        features.tick();
        assertThat(sent()).as("đợi một chút xem có vế kia không").isEqualTo(before);
        clock.advance(Duration.ofMinutes(3));
        features.tick();
        assertThat(last().text()).contains("LE THI BINH", "TRA NO ANH NAM");
        assertThat(entries()).isZero();
    }

    @Test
    void bigTransferWithoutAReasonIsAskedUnlessItIsKnown() {
        connectPhone(true);
        vcb("-20,000,000", "28-12-2026 12:01:10", "1,948,000", "NGUYEN VAN AN chuyen tien");
        assertThat(entries()).isZero();
        clock.advance(Duration.ofMinutes(3));
        features.tick();
        assertThat(last().text()).contains("vừa trừ 20.000.000");
        say("mua xe máy 32tr");
        vcb("-32,000,000", "28-12-2026 12:09:10", "948,000", "NGUYEN VAN AN chuyen tien");
        assertThat(spent()).as("đã gõ rồi thì ghép, không hỏi").isEqualTo(32_000_000);
    }

    @Test
    void eveningTableWarnsAboutLimits() {
        connectPhone(true);
        say("ngân sách ăn uống 100k");
        say("đồng ý");
        vcb("-95,000", "28-12-2026 12:01:10", "1,948,000", "HIGHLANDS");
        at("2026-12-28T21:00");
        features.tick();
        assertThat(last().text()).contains("HIGHLANDS · 95.000", "Hạn mức", "Ăn uống");
    }

    @Test
    void codesAreNeverKept() {
        connectPhone(true);
        long before = db.queryForObject("select count(*) from bank_feed_event", Long.class);
        int sent = sent();
        assertThat(post("VCB: Ma OTP 123456 cho giao dich 500,000 VND TK 0123456789. Khong chia se ma nay.")).isEqualTo(200);
        assertThat(db.queryForObject("select count(*) from bank_feed_event", Long.class)).isEqualTo(before);
        assertThat(sent()).isEqualTo(sent);
    }

    @Test
    void unreadableBankNoticeIsMentionedOncePerDay() {
        connectPhone(true);
        post("VCB: TK 0123456789 giao dich that bai VND. Lien he 1900545413");
        assertThat(last().text()).contains("không đọc ra số tiền");
        int before = sent();
        post("VCB: TK 0123456789 giao dich that bai VND. Lien he 1900545413");
        post("(QC) Uu dai hoan tien 50% khi mo the, dang ky ngay");
        assertThat(sent()).isEqualTo(before);
    }

    @Test
    void correctionIsRememberedNextTime() {
        connectPhone(true);
        vcb("-52,000", "28-12-2026 12:01:10", "1,948,000", "GRAB");
        at("2026-12-28T21:00");
        features.tick();
        tap("1");
        tap("Đổi nhóm");
        assertThat(tap("Ăn uống")).contains("sang nhóm Ăn uống", "Lần sau", "1. GRAB · 52.000");
        vcb("-61,000", "28-12-2026 21:20:10", "1,887,000", "GRAB");
        assertThat(say("khoản tự ghi")).contains("GRAB · 61.000").contains("Ăn uống").doesNotContain("Đi lại");
        assertThat(say("1 là đi lại")).contains("sang nhóm Đi lại");
        assertThat(say("bỏ khoản 1")).contains("Đã bỏ “GRAB”");
        assertThat(spent()).isEqualTo(52_000);
    }

    // ------------------------------------------------------------------ khoản cố định

    @Test
    void rentIsRecordedByItselfEveryMonth() {
        assertThat(say("tiền nhà 3tr mỗi tháng ngày 5 tự ghi giúp mình")).contains("“Tiền nhà” 3.000.000", "ngày 5 hằng tháng", "Sinh hoạt", "Lần đầu: 05/01",
                "không chuyển tiền thay bạn");
        at("2027-01-04T19:00");
        features.tick();
        assertThat(last().text()).contains("Mai mình tự ghi “Tiền nhà” · 3.000.000");
        assertThat(entries()).isZero();
        at("2027-01-05T06:00");
        features.tick();
        assertThat(spent()).isEqualTo(3_000_000);
        assertThat(db.queryForObject("select spent_on from spending_entry where user_id=?", LocalDate.class, user())).isEqualTo("2027-01-05");
        int before = sent();
        at("2027-01-05T08:01");
        reminders.tick();
        features.tick();
        assertThat(sent()).as("đã ghi rồi thì lời nhắc hóa đơn im").isEqualTo(before);
        at("2027-01-05T21:00");
        features.tick();
        assertThat(last().text()).contains("1. Tiền nhà · 3.000.000", "khoản cố định");
        at("2027-02-05T07:00");
        features.tick();
        assertThat(spent()).isEqualTo(6_000_000);
    }

    @Test
    void oneMonthCanBeDifferentOrSkipped() {
        say("tiền nhà 3tr ngày 5 hằng tháng tự ghi");
        at("2027-01-04T19:30");
        features.tick();
        assertThat(say("3tr2")).contains("tháng 1", "3.200.000", "Các kỳ sau vẫn 3.000.000");
        at("2027-01-05T06:30");
        features.tick();
        assertThat(spent()).isEqualTo(3_200_000);
        at("2027-02-04T19:30");
        features.tick();
        assertThat(tap("Bỏ qua kỳ này")).contains("tháng 2");
        at("2027-02-05T07:00");
        features.tick();
        assertThat(spent()).isEqualTo(3_200_000);
        assertThat(say("khoản cố định")).contains("Ngày 5 · Tiền nhà · 3.000.000", "tự ghi");
        tap("Tiền nhà");
        tap("Đổi số tiền");
        assertThat(say("3tr5")).contains("Từ giờ “Tiền nhà” là 3.500.000");
        at("2027-03-05T07:00");
        features.tick();
        assertThat(spent()).isEqualTo(6_700_000);
    }

    @Test
    void monthlyAmountWithoutSayingAutoIsAsked() {
        assertThat(say("internet 200k mỗi tháng ngày 10")).contains("“Internet” 200.000", "tự ghi vào sổ khi tới ngày, hay chỉ nhắc?");
        assertThat(say("tự ghi")).contains("Từ giờ mình tự ghi “Internet”", "Lần đầu: 10/01");
        assertThat(say("tắt tự ghi internet")).contains("không tự ghi nữa");
        assertThat(say("tự ghi internet")).contains("Từ giờ mình tự ghi");
        say("học phí của con 1tr5 cuối tháng hằng tháng");
        assertThat(tap("Chỉ nhắc")).contains("chỉ nhắc “Học phí của con” 1.500.000", "ngày cuối tháng");
        assertThat(say("lương 15tr ngày 5 hằng tháng tự ghi")).contains("mới tự ghi được khoản phải trả");
    }

    @Test
    void missingDayIsAsked() {
        assertThat(say("tự ghi tiền gửi xe 120k hằng tháng")).contains("“Tiền gửi xe” 120.000", "ngày mấy hằng tháng");
        assertThat(say("mùng 1")).contains("Từ giờ mình tự ghi “Tiền gửi xe”", "ngày 1 hằng tháng", "Lần đầu: 01/01");
        assertThat(say("tien nha 3tr ngay 5 hang thang tu ghi")).as("gõ không dấu").contains("“Tien nha” 3.000.000");
        assertThat(say("trả góp xe máy 2tr1 mùng 10 hàng tháng tự ghi luôn nhé")).contains("“Trả góp xe máy” 2.100.000", "ngày 10");
    }

    @Test
    void rentPaidByTransferIsNotCountedTwice() {
        say("tiền nhà 3tr ngày 5 hằng tháng tự ghi");
        connectPhone(true);
        at("2027-01-04T10:00");
        vcb("-3,000,000", "04-01-2027 10:00:10", "1,948,000", "NGUYEN VAN AN chuyen tien");
        assertThat(spent()).isEqualTo(3_000_000);
        at("2027-01-05T06:30");
        features.tick();
        assertThat(spent()).as("chuyển trước một ngày").isEqualTo(3_000_000);
        assertThat(labels()).containsExactly("Tiền nhà");
        at("2027-02-05T06:30");
        features.tick();
        assertThat(spent()).isEqualTo(6_000_000);
        at("2027-02-06T09:00");
        vcb("-3,000,000", "06-02-2027 09:00:10", "1,000,000", "NGUYEN VAN AN chuyen tien");
        assertThat(spent()).as("chuyển sau một ngày").isEqualTo(6_000_000);
    }

    @Test
    void undoingRentFromTheTableDoesNotBringItBack() {
        say("tiền nhà 3tr ngày 5 hằng tháng tự ghi");
        at("2027-01-05T06:30");
        features.tick();
        assertThat(spent()).isEqualTo(3_000_000);
        at("2027-01-05T21:00");
        features.tick();
        tap("1");
        assertThat(tap("Bỏ khoản này")).contains("Đã bỏ “Tiền nhà”");
        clock.advance(Duration.ofMinutes(5));
        features.tick();
        assertThat(spent()).isZero();
    }

    @Test
    void namesThatLookLikeOtherWordsWithoutAccentsAreKept() {
        for (var said : Map.of("gửi bố mẹ 2tr ngày 1 hằng tháng tự ghi", "“Gửi bố mẹ” 2.000.000", "phí sử dụng phần mềm 200k ngày 3 hằng tháng tự ghi",
                "“Phí sử dụng phần mềm” 200.000", "trả lương giúp việc 4tr ngày 30 hằng tháng tự ghi", "“Lương giúp việc” 4.000.000",
                "mình muốn bot tự ghi tiền phòng 2 3tr ngày 5 hằng tháng", "phòng 2” 3.000.000").entrySet())
            assertThat(say(said.getKey())).as(said.getKey()).contains(said.getValue());
        say("mỗi tháng ngày 15 đóng tiền mạng 250k");
        assertThat(say("tự ghi tiền mạng")).as("hóa đơn đã có từ trước").contains("Từ giờ mình tự ghi", "250.000", "Lần đầu: 15/01");
    }

    @Test
    void ordinarySentencesAreNotTakenAsFixedCosts() {
        for (String text : List.of("nhắc mình đóng tiền nhà ngày 5 hằng tháng", "mỗi tháng chỉ tiêu 8tr thôi", "họp phụ huynh ngày 5 hằng tháng",
                "hôm qua đóng tiền nhà 3tr", "trả nợ Lan 1tr ngày 5 hằng tháng")) {
            say(text);
            assertThat(last().text()).as(text).doesNotContain("tự ghi vào sổ khi tới ngày", "Từ giờ mình tự ghi");
        }
    }
}
