package vn.botnhacviec.feature;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.bankstatement.utils.SpreadsheetReader;
import vn.botnhacviec.bankstatement.utils.StatementTableParser;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.dto.CardState;
import vn.botnhacviec.flashcard.utils.SpacedRepetitionCalculator;
import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentShare;
import vn.botnhacviec.rent.dto.RentBill;
import vn.botnhacviec.rent.dto.RentPart;
import vn.botnhacviec.rent.utils.RentCalculator;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.support.SampleStatement;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tiền trọ, sao kê, sức khỏe, nhật ký, thẻ ôn bài: phần chạy theo giờ và phần tính toán. */
class HomeAndStudyTest extends FlowTestBase {

    private static final Instant START = Instant.parse("2026-12-16T03:00:00Z");

    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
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

    private String press(String chat, String label) {
        var button = telegram.last(chat).buttons().stream().flatMap(List::stream).filter(b -> b.label().equals(label)).findFirst().orElseThrow();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), button.data(), "1", "").withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    private String send(String chat, String name, byte[] data, String caption) {
        String file = UUID.randomUUID().toString();
        telegram.photoStore.put(file, data);
        String ref = "file:" + Base64.getUrlEncoder().encodeToString(name.getBytes(StandardCharsets.UTF_8)) + ":" + file;
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", caption).withPhoto(ref).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    private void at(String local) {
        clock.set(Instant.parse(local + ":05Z").minusSeconds(7 * 3600));
    }

    private List<String> sentAt(String chat, String local) {
        int before = telegram.sent.size();
        at(local);
        features.tick();
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(chat)).map(s -> s.message().text()).toList();
    }

    private long user(String chat) {
        return db.queryForObject("select user_id from channel_account where external_user_id=?", Long.class, chat);
    }

    // ------------------------------------------------------------------ thẻ ôn bài

    @Test
    void spacedRepetitionStretchesAndShrinks() {
        LocalDate today = LocalDate.of(2026, 12, 16);
        var state = new CardState(today, 0, SpacedRepetitionCalculator.START_EASE, 0, 0);
        var first = SpacedRepetitionCalculator.next(state, ReviewGrade.GOOD, today);
        var second = SpacedRepetitionCalculator.next(first, ReviewGrade.GOOD, today);
        var third = SpacedRepetitionCalculator.next(second, ReviewGrade.GOOD, today);
        assertThat(List.of(first.intervalDays(), second.intervalDays(), third.intervalDays())).as("SM-2: 1, 6, rồi nhân 2,5").containsExactly(1, 6, 15);
        var forgot = SpacedRepetitionCalculator.next(third, ReviewGrade.AGAIN, today);
        assertThat(forgot.dueOn()).as("quên thì gặp lại trong ngày").isEqualTo(today);
        assertThat(forgot.lapses()).isEqualTo(1);
        assertThat(SpacedRepetitionCalculator.next(third, ReviewGrade.EASY, today).intervalDays()).isGreaterThan(SpacedRepetitionCalculator.next(third, ReviewGrade.GOOD, today).intervalDays());
        for (int i = 0; i < 40; i++) state = SpacedRepetitionCalculator.next(state, ReviewGrade.EASY, today);
        assertThat(state.intervalDays()).as("không giãn quá một năm").isEqualTo(365);
        assertThat(CardState.unpack(third.pack())).isEqualTo(third);
    }

    @Test
    void aWeekAwayDoesNotPileUpCards() {
        String chat = chat();
        String cards = IntStream.rangeClosed(1, 60).mapToObj(i -> "word" + i + " = nghĩa " + i).collect(Collectors.joining("\n"));
        assertThat(say(chat, "thêm từ:\n" + cards)).contains("60 thẻ");
        say(chat, "ôn bài");
        say(chat, "hôm nay ôn 60 thẻ thôi");
        for (int i = 0; i < 60; i++) {
            clock.advance(java.time.Duration.ofSeconds(5));
            say(chat, "nhớ");
        }
        assertThat(telegram.last(chat).text()).contains("Đã ôn 60 thẻ");
        at("2026-12-26T09:00");
        assertThat(say(chat, "ôn bài")).as("60 thẻ cũ tới hạn, chỉ bắt ôn 30").contains("dồn 60 thẻ", "chỉ ôn 30", "Còn 30 thẻ");
        assertThat(db.queryForObject("select max(n) from (select count(*) n from flashcard where user_id=? group by due_on)", Long.class, user(chat))).as("không ngày nào quá 30 thẻ").isLessThanOrEqualTo(30L);
    }

    @Test
    void cardsAreGradedWithButtons() {
        String chat = chat();
        say(chat, "thêm từ: apple = quả táo; borrow = mượn");
        assertThat(say(chat, "ôn bài")).contains("apple").doesNotContain("quả táo");
        assertThat(press(chat, "Xem đáp án")).contains("quả táo");
        assertThat(press(chat, "Quên")).contains("trong hôm nay", "borrow");
        assertThat(press(chat, "Dễ")).as("thẻ vừa quên quay lại sau cùng").contains("sau 4 ngày", "apple");
        assertThat(say(chat, "nhớ")).contains("ôn xong", "Đã ôn 3 thẻ, nhớ 2");
        assertThat(say(chat, "à nhầm, quên")).contains("chấm lại", "trong hôm nay");
        assertThat(db.queryForObject("select front_enc from flashcard where user_id=? order by id limit 1", String.class, user(chat))).as("thẻ được mã hóa").doesNotContain("apple");
    }

    // ------------------------------------------------------------------ tiền trọ

    private static RentPart part(List<RentPart> parts, String name) {
        return parts.stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void rentSharesAlwaysAddUp() throws Exception {
        var people = new ArrayList<RentPerson>();
        for (String name : List.of("Lan", "Nam")) {
            var person = new RentPerson(1L, name);
            var id = RentPerson.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(person, (long) people.size() + 1);
            people.add(person);
        }
        for (long total : new long[]{3_245_000, 1, 999, 1_000_003, 7_777_777}) {
            var bill = new RentBill(LocalDate.of(2026, 12, 1), List.of(new RentBill.Line("Tiền phòng", total)), "", null);
            var shares = new HashMap<Long, RentShare>();
            var late = new RentShare(1L, 1L);
            late.setFromDay(15);
            shares.put(1L, late);
            var parts = RentCalculator.split(bill, 3, people, shares);
            assertThat(parts.stream().mapToLong(RentPart::amount).sum()).as("cộng lại đúng bằng tổng").isEqualTo(total);
            var half = new RentShare(1L, 2L);
            half.setRatioPercent(RentConstants.HALF_RATIO);
            half.setExtra(50_000);
            shares.put(2L, half);
            assertThat(RentCalculator.split(bill, 3, people, shares).stream().mapToLong(RentPart::amount).sum()).isEqualTo(total);
            assertThat(RentCalculator.split(bill, 3, people, shares)).allMatch(p -> p.amount() >= 0);
        }
        // Lan vào từ ngày 15 tháng 12: ở 17 trên 31 ngày
        var bill = new RentBill(LocalDate.of(2026, 12, 1), List.of(new RentBill.Line("Tiền phòng", 7_900_000)), "", null);
        var late = new RentShare(1L, 1L);
        late.setFromDay(15);
        var parts = RentCalculator.split(bill, 3, people, new HashMap<>(java.util.Map.of(1L, late)));
        assertThat(part(parts, "Lan").amount()).as("17/79 của 7,9 triệu").isEqualTo(1_700_000);
        assertThat(part(parts, "Nam").amount()).isEqualTo(3_100_000);
    }

    @Test
    void rentFromMeterToDebts() {
        String chat = chat();
        say(chat, "phòng trọ giá 3 triệu một tháng");
        say(chat, "điện 3.500 một số, nước 100k một người");
        say(chat, "có 3 người: mình, Lan, Nam");
        say(chat, "số điện đầu là 1.180");
        assertThat(say(chat, "số điện 1.100")).as("số mới nhỏ hơn số cũ").contains("nhỏ hơn số cũ");
        assertThat(say(chat, "số điện 1.250")).contains("Điện 70 số", "245.000", "3.545.000");
        assertThat(say(chat, "ghi nợ từng người đi")).contains("Lan", "Nam");
        long uid = user(chat);
        assertThat(db.queryForObject("select sum(amount) from personal_debt where user_id=? and closed=false and receivable=true", Long.class, uid)).isEqualTo(1_182_000L + 1_181_000L);
        say(chat, "ghi nợ từng người đi");
        assertThat(db.queryForObject("select sum(amount) from personal_debt where user_id=? and closed=false", Long.class, uid)).as("nhắn lại không ghi hai lần").isEqualTo(1_182_000L + 1_181_000L);
        assertThat(say(chat, "Lan đưa rồi")).contains("Còn chờ: Nam");
        assertThat(db.queryForObject("select count(*) from personal_debt where user_id=? and closed=false", Long.class, uid)).as("nợ của Lan đóng lại").isEqualTo(1L);
        assertThat(say(chat, "ai chưa đưa tiền")).contains("Nam").doesNotContain("Lan");
    }

    @Test
    void rentIsRemindedBeforeItIsDue() {
        String chat = chat();
        say(chat, "phòng trọ giá 3 triệu một tháng");
        say(chat, "đóng ngày 31 hàng tháng");
        say(chat, "nhắc mình trước 2 ngày");
        assertThat(sentAt(chat, "2026-12-28T10:00")).isEmpty();
        assertThat(sentAt(chat, "2026-12-29T10:00")).singleElement().asString().contains("2 ngày", "31/12", "3.000.000");
        assertThat(sentAt(chat, "2026-12-29T15:00")).as("mỗi kỳ nhắc một lần").isEmpty();
        assertThat(say(chat, "mình đóng cho chủ rồi")).contains("3.000.000");
        assertThat(sentAt(chat, "2027-02-26T10:00")).as("tháng Hai không có ngày 31").singleElement().asString().contains("28/02");
    }

    // ------------------------------------------------------------------ nhật ký, sức khỏe

    @Test
    void journalAsksThenGivesUpQuietly() {
        String chat = chat();
        say(chat, "bật nhật ký 21h30");
        assertThat(sentAt(chat, "2026-12-16T21:00")).isEmpty();
        assertThat(sentAt(chat, "2026-12-16T21:31")).singleElement().asString().startsWith("📔").endsWith("?");
        say(chat, "ăn phở 50k");
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=?", Long.class, user(chat))).as("lệnh rõ thì vẫn ghi chi").isEqualTo(1L);
        at("2026-12-16T23:30");
        assertThat(say(chat, "nay mệt mà xong việc")).as("trong ba giờ vẫn là câu trả lời").contains("nhật ký");
        for (int day = 17; day < 24; day++) assertThat(sentAt(chat, "2026-12-" + day + "T21:31")).as("tối " + day).hasSize(1);
        assertThat(sentAt(chat, "2026-12-24T21:31")).as("bảy tối không trả lời thì thôi hỏi").singleElement().asString().contains("tạm thôi hỏi");
        assertThat(sentAt(chat, "2026-12-25T21:31")).isEmpty();
        assertThat(say(chat, "tháng này mình viết gì")).contains("nay mệt mà xong việc");
        assertThat(db.queryForObject("select content_enc from journal_entry where user_id=?", String.class, user(chat))).doesNotContain("mệt");
    }

    @Test
    void lateReplyIsNotSwallowedByTheJournal() {
        String chat = chat();
        say(chat, "bật nhật ký 20h");
        assertThat(sentAt(chat, "2026-12-16T20:01")).hasSize(1);
        at("2026-12-17T06:00");
        say(chat, "hôm nay trời đẹp quá");
        assertThat(db.queryForObject("select count(*) from journal_entry where user_id=?", Long.class, user(chat))).isZero();
    }

    @Test
    void healthNumbersKeepUnitsAndNeverDiagnose() {
        String chat = chat();
        assertThat(say(chat, "huyết áp 180/120")).contains("180/120 mmHg").doesNotContainIgnoringCase("cao huyết áp");
        assertThat(say(chat, "có cao không")).contains("bác sĩ", "115");
        assertThat(say(chat, "cân nặng 650kg")).as("gõ nhầm").contains("chưa ghi");
        say(chat, "mục tiêu ngày uống 2 lít nước");
        say(chat, "uống 500ml");
        assertThat(say(chat, "uống 2 ly nước")).contains("1 lít", "2 lít");
        assertThat(say(chat, "nhắc mình uống nước mỗi 2 tiếng")).contains("8h tới 21h");
        assertThat(db.queryForObject("select count(*) from reminder where user_id=? and status='PENDING'", Long.class, user(chat))).isEqualTo(1L);
        say(chat, "tắt nhắc uống nước");
        assertThat(db.queryForObject("select count(*) from reminder where user_id=? and status='PENDING'", Long.class, user(chat))).isZero();
        assertThat(db.queryForObject("select count(*) from health_metric where user_id=? and value_enc like '%180%'", Long.class, user(chat))).as("số đo được mã hóa").isZero();
    }

    // ------------------------------------------------------------------ sao kê

    private long spending(String chat) {
        return db.queryForObject("select count(*) from spending_entry where user_id=?", Long.class, user(chat));
    }

    @Test
    void statementIsReviewedBeforeAnythingIsWritten() {
        String chat = chat();
        say(chat, "hôm qua ăn phở 70k");
        db.update("update spending_entry set spent_on=? where user_id=?", java.sql.Date.valueOf(LocalDate.of(2026, 12, 5)), user(chat));
        byte[] file = SampleStatement.workbook();
        String preview = send(chat, "saoke.xlsx", file, "");
        assertThat(preview).contains("01/12/2026 → 13/12/2026", "1 dòng có thể đã ghi rồi", "2 dòng chuyển nội bộ", "ghi đi");
        assertThat(spending(chat)).as("chưa đồng ý thì chưa ghi").isEqualTo(1L);
        say(chat, "từ giờ CIRCLE K luôn là mua sắm");
        assertThat(say(chat, "ghi đi")).contains("Đã ghi 14 khoản", "thu 15.000.000");
        assertThat(spending(chat)).isEqualTo(15L);
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=? and refund_of is not null", Long.class, user(chat))).as("Shopee hoàn tiền trừ vào khoản đã mua").isEqualTo(1L);
        assertThat(send(chat, "saoke.xlsx", file, "")).contains("đã nhập ngày");
        assertThat(spending(chat)).isEqualTo(15L);
        say(chat, "hoàn tác");
        assertThat(spending(chat)).as("phải đồng ý mới bỏ").isEqualTo(15L);
        assertThat(say(chat, "chắc chắn")).contains("14 khoản");
        assertThat(spending(chat)).as("khoản ghi tay còn nguyên").isEqualTo(1L);
    }

    @Test
    void overlappingFilesDoNotCountTwice() {
        String chat = chat();
        String head = "Ngày giao dịch;Ghi nợ;Ghi có;Nội dung\n";
        String a = "01/12/2026;45,000;;GRAB 1\n02/12/2026;60,000;;HIGHLANDS 2\n02/12/2026;60,000;;HIGHLANDS 2\n";
        String b = "03/12/2026;70,000;;WINMART 3\n";
        assertThat(send(chat, "a.csv", (head + a).getBytes(StandardCharsets.UTF_8), "")).contains("3 dòng").doesNotContain("đã ghi rồi");
        assertThat(say(chat, "ghi đi")).as("hai lần mua y hệt nhau là hai khoản").contains("Đã ghi 3 khoản");
        assertThat(send(chat, "ab.csv", (head + a + b).getBytes(StandardCharsets.UTF_8), "")).contains("3 dòng có thể đã ghi rồi");
        assertThat(say(chat, "ghi đi")).contains("Đã ghi 1 khoản");
        assertThat(spending(chat)).isEqualTo(4L);
    }

    @Test
    void unknownColumnsCanBeTaught() {
        String chat = chat();
        byte[] odd = "A,B,C,D\n16/12/2026,x,GRAB,45000\n".getBytes(StandardCharsets.UTF_8);
        say(chat, "nhập sao kê");
        assertThat(send(chat, "la.csv", odd, "")).contains("chưa nhận ra các cột");
        assertThat(say(chat, "cột ngày A, nội dung C, tiền ra D, tiền vào E")).contains("nhớ các cột");
        assertThat(send(chat, "la.csv", odd, "")).contains("GRAB", "45.000");
    }

    @Test
    void ordinarySpreadsheetIsStillStored() {
        String chat = chat();
        say(chat, "chào");
        assertThat(send(chat, "diem.csv", "Họ tên,Điểm\nLan,9\n".getBytes(StandardCharsets.UTF_8), "")).contains("Đã lưu tài liệu");
        assertThat(db.queryForObject("select count(*) from statement_import where user_id=?", Long.class, user(chat))).isZero();
    }

    private static byte[] zip(String sheet) throws IOException {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            zip.write(sheet.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }

    @Test
    void hostileSpreadsheetsAreRefused() throws IOException {
        byte[] entity = zip("<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///c:/windows/win.ini\">]><worksheet><sheetData><row><c><v>&e;</v></c></row></sheetData></worksheet>");
        assertThatThrownBy(() -> SpreadsheetReader.read("a.xlsx", entity)).as("không mở tệp ngoài").isInstanceOf(SpreadsheetReader.UnreadableException.class);
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            byte[] zeros = new byte[1024 * 1024];
            for (int i = 0; i < 70; i++) zip.write(zeros);
            zip.closeEntry();
        }
        assertThat(out.size()).as("nén còn rất nhỏ").isLessThan(200_000);
        assertThatThrownBy(() -> SpreadsheetReader.read("b.xlsx", out.toByteArray())).as("bung ra quá lớn").isInstanceOf(SpreadsheetReader.UnreadableException.class);
        String chat = chat();
        say(chat, "nhập sao kê");
        assertThat(send(chat, "matkhau.xlsx", new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, 0, 0}, "")).contains("mật khẩu");
    }

    @Test
    void bankNumbersAndDatesAreRead() {
        assertThat(List.of("1,250,000", "1.250.000", "1,250,000.00", "1250000", "1.25E6", "1 250 000 VND").stream().map(s -> StatementTableParser.amount(s).orElseThrow()).distinct().toList()).containsExactly(1_250_000L);
        assertThat(StatementTableParser.amount("-50,000").orElseThrow()).isEqualTo(-50_000);
        assertThat(StatementTableParser.amount("(50,000)").orElseThrow()).isEqualTo(-50_000);
        assertThat(StatementTableParser.amount("abc")).isEmpty();
        assertThat(List.of("16/12/2026", "16-12-2026 08:30:11", "2026-12-16T08:00", "46372", "16/12/26").stream().map(StatementTableParser::day).distinct().toList()).containsExactly(LocalDate.of(2026, 12, 16));
        assertThat(StatementTableParser.day("Tổng cộng")).isNull();
        assertThat(StatementTableParser.day("31/02/2026")).isNull();
        assertThat(SpreadsheetReader.columnOf("AB12")).isEqualTo(27);
    }
}
