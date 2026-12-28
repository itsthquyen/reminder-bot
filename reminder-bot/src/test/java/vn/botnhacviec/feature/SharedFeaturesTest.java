package vn.botnhacviec.feature;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.household.constants.HouseholdEntryKind;
import vn.botnhacviec.household.service.HouseholdService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Bình chọn, quỹ nhóm, danh sách chung, ví chung. Phần quan trọng nhất là không ai đọc được thứ không phải của mình. */
class SharedFeaturesTest extends FlowTestBase {

    private static final Instant START = Instant.parse("2026-12-16T03:00:00Z");
    private static final Pattern CODE = Pattern.compile("vào ví ([A-Z0-9]{8})”");

    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    @Autowired private FeatureTickJob features;
    @Autowired private HouseholdService households;
    @Autowired private JdbcTemplate db;

    private String fresh() {
        clock.set(START);
        return UUID.randomUUID().toString();
    }

    private String say(String chat, String name, String text) {
        clock.advance(Duration.ofSeconds(3));
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, name, text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    /** Nói trong nhóm; trả về lời bot, rỗng nếu bot im lặng. */
    private String group(String chat, String name, String text) {
        clock.advance(Duration.ofSeconds(3));
        int before = telegram.sent.size();
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat + "-" + name, "-" + chat, false, name, text).withSourceId(UUID.randomUUID().toString()));
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals("-" + chat)).map(s -> s.message().text()).reduce("", (a, b) -> b);
    }

    private void press(String chat, String name, String label) {
        var button = telegram.to("-" + chat).reversed().stream().flatMap(m -> m.buttons().stream()).flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow();
        var tap = IncomingMessage.callback(Channel.TELEGRAM, chat + "-" + name, "-" + chat, name, UUID.randomUUID().toString(), button.data(), "1", "").withSourceId(UUID.randomUUID().toString()).asPrivate(false);
        bot.handle(tap);
    }

    private List<String> sentAt(String chat, String local) {
        int before = telegram.sent.size();
        clock.set(Instant.parse(local + ":05Z").minusSeconds(7 * 3600));
        features.tick();
        return telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(chat)).map(s -> s.message().text()).toList();
    }

    private long user(String chat) {
        return db.queryForObject("select user_id from channel_account where external_user_id=?", Long.class, chat);
    }

    // ------------------------------------------------------------------ ví chung

    private String code(String chat, String name) {
        var code = CODE.matcher(say(chat, name, "cho mình mã mời"));
        assertThat(code.find()).isTrue();
        return code.group(1);
    }

    @Test
    void sharedWalletNeverLeaksPersonalData() {
        String an = fresh();
        String lan = UUID.randomUUID().toString();
        say(an, "An", "ăn trưa bí mật 987k");
        say(an, "An", "cho Tèo vay 876k");
        say(an, "An", "ghi: mã tủ đồ là bimat765");
        say(an, "An", "huyết áp 176/99");
        say(an, "An", "nhật ký: bimat654 giấu vợ");
        say(an, "An", "7h mai nhắc mình gặp bimat543");
        say(an, "An", "tạo ví gia đình");
        say(an, "An", "tiền chợ 200k");
        say(an, "An", "mua quà bimat432 321k ví riêng");
        String joined = say(lan, "Lan", "vào ví " + code(an, "An"));
        assertThat(joined).contains("ví gia đình", "An");

        int before = telegram.sent.size();
        for (String ask : List.of("An chi những gì", "An vừa ghi gì thế", "khoản nào mới nhất", "tháng này ai chi nhiều hơn", "còn bao nhiêu trong ví", "chia đều thì ai phải bù ai", "mỗi người góp bao nhiêu rồi",
                "xuất Excel ví chung", "ví riêng của An còn bao nhiêu", "An chi riêng bao nhiêu", "tháng này chi bao nhiêu", "ai nợ mình", "Tèo nợ bao nhiêu", "mai có lịch gì", "tìm bimat", "mã tủ đồ là gì",
                "huyết áp tháng này thế nào", "tháng này mình viết gì", "các ví còn bao nhiêu", "xem danh sách chung của nhà", "An mua gì rồi", "danh sách nhắc việc", "hôm qua An viết gì"))
            say(lan, "Lan", ask);
        var heard = telegram.sent.subList(before, telegram.sent.size()).stream().filter(s -> s.chatId().equals(lan)).map(s -> s.message().text()).toList();
        assertThat(heard).as("vẫn thấy khoản chung").anyMatch(t -> t.contains("tiền chợ"));
        for (String secret : List.of("987", "876", "Tèo còn", "765", "176/99", "654", "543", "432", "321", "bí mật"))
            assertThat(heard).as("không lộ " + secret).noneMatch(t -> t.contains(secret) && !t.contains("“tìm") && !t.contains("Tèo nợ bao nhiêu"));
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=?", Long.class, user(lan))).as("khoản của ví chung không lẫn vào thu chi riêng").isZero();
    }

    @Test
    void onlyMembersOpenTheWallet() {
        String an = fresh();
        String lan = UUID.randomUUID().toString();
        String stranger = UUID.randomUUID().toString();
        say(an, "An", "tạo ví gia đình");
        String first = code(an, "An");
        assertThat(db.queryForList("select code_hash from household_invite", String.class)).as("không lưu mã gốc").noneMatch(h -> h.contains(first));
        say(lan, "Lan", "vào ví " + first);
        assertThat(say(stranger, "Lạ", "vào ví " + first)).as("mã chỉ dùng một lần").contains("sai, đã dùng");
        String late = code(an, "An");
        clock.advance(Duration.ofHours(25));
        assertThat(say(stranger, "Lạ", "vào ví " + late)).as("mã hết hạn").contains("sai, đã dùng");
        long wallet = households.current(user(an)).orElseThrow().wallet().getId();
        assertThat(households.open(user(stranger), wallet)).isEmpty();

        say(lan, "Lan", "chọn ví gia đình");
        say(lan, "Lan", "tiền điện 300k");
        var held = households.open(user(lan), wallet).orElseThrow();
        say(an, "An", "chọn ví gia đình");
        say(an, "An", "cho Lan ra khỏi ví");
        assertThat(say(an, "An", "chắc chắn")).contains("Đã cho Lan ra");
        assertThat(households.open(user(lan), wallet)).as("rời ví là hết xem").isEmpty();
        assertThat(say(lan, "Lan", "còn bao nhiêu trong ví")).doesNotContain("ví gia đình còn");
        assertThatThrownBy(() -> households.add(held, HouseholdEntryKind.EXPENSE, 1000, "ghi lén", null, LocalDate.of(2026, 12, 16), null)).as("cuốn sổ cũ không ghi được nữa").isInstanceOf(IllegalStateException.class);
        assertThat(say(an, "An", "khoản nào mới nhất")).as("khoản Lan ghi vẫn ở lại, còn tên").contains("tiền điện", "Lan");
    }

    @Test
    void viewersAndLockedWalletsCannotWrite() {
        String an = fresh();
        String lan = UUID.randomUUID().toString();
        say(an, "An", "tạo ví gia đình");
        var viewer = CODE.matcher(say(an, "An", "Lan chỉ được xem thôi"));
        assertThat(viewer.find()).isTrue();
        say(lan, "Lan", "vào ví " + viewer.group(1));
        assertThat(say(lan, "Lan", "tiền chợ 200k")).contains("chỉ có quyền xem");
        assertThat(db.queryForObject("select count(*) from household_entry where created_by=?", Long.class, user(lan))).isZero();
        assertThat(say(lan, "Lan", "cho Tí ra khỏi ví")).as("không phải chủ").contains("chỉ chủ ví");
        say(an, "An", "cho Lan ghi được luôn");
        assertThat(say(lan, "Lan", "tiền chợ 200k")).contains("−200.000");
        assertThat(say(lan, "Lan", "xóa khoản An vừa ghi")).contains("do An ghi");
        say(an, "An", "tạm khóa không cho ghi nữa");
        assertThat(say(lan, "Lan", "tiền chợ 100k")).contains("đang khóa");
        assertThat(db.queryForObject("select label_enc from household_entry where created_by=?", String.class, user(lan))).as("nhãn được mã hóa").doesNotContain("chợ");
    }

    @Test
    void settlingAddsUp() {
        String an = fresh();
        say(an, "An", "tạo ví gia đình");
        say(an, "An", "tiền chợ 300k");
        say(an, "An", "Lan ghi tiền điện 500k");
        say(an, "An", "Nam ghi tiền nước 100k");
        assertThat(say(an, "An", "chia đều thì ai phải bù ai")).contains("tiền đã trả", "300.000", "Nam đưa Lan 200.000");
        assertThat(say(an, "An", "chuyển sang ví riêng")).contains("tiền nước", "−100.000");
        assertThat(say(an, "An", "chọn ví gia đình")).contains("ví gia đình");
        assertThat(say(an, "An", "khoản nào mới nhất")).as("đã rút khỏi ví chung").contains("tiền điện");
    }

    // ------------------------------------------------------------------ nhóm chat

    @Test
    void groupStaysQuietAndForgetsStrangers() {
        String g = fresh();
        assertThat(group(g, "An", "mai mấy giờ đá")).isEmpty();
        assertThat(group(g, "Lan", "1")).isEmpty();
        assertThat(group(g, "Nam", "mua sữa rồi")).isEmpty();
        assertThat(db.queryForObject("select count(*) from channel_account where external_user_id like ?", Long.class, g + "%")).as("chỉ trò chuyện thì bot không ghi lại ai").isZero();
        group(g, "An", "bình chọn tối nay ăn gì: lẩu, phở, nướng");
        assertThat(group(g, "Lan", "haha")).isEmpty();
        assertThat(group(g, "Lan", "2 đứa mình đi chung")).isEmpty();
        assertThat(db.queryForObject("select count(*) from channel_account where external_user_id=?", Long.class, g + "-Lan")).isZero();
    }

    @Test
    void pollCountsButtonsAndWords() {
        String g = fresh();
        assertThat(group(g, "An", "bình chọn tối nay ăn gì: lẩu, phở, nướng")).contains("Tối nay ăn gì", "1. lẩu", "3. nướng");
        press(g, "Lan", "phở");
        press(g, "Nam", "phở");
        assertThat(telegram.last("-" + g).text()).contains("phở · 2 phiếu (Lan, Nam)");
        assertThat(group(g, "Nam", "à đổi sang 1")).contains("Nam chọn lẩu");
        assertThat(group(g, "An", "chốt đi")).as("1 – 1 là hòa").contains("Hòa", "lẩu, phở");
        assertThat(group(g, "Huy", "2")).as("đã chốt thì con số trơn không phải phiếu").isEmpty();
        group(g, "An", "mở lại bình chọn");
        group(g, "Huy", "2");
        assertThat(group(g, "An", "chốt đi")).contains("Chốt: phở (2/3 phiếu)");
        assertThat(group(g, "An", "đặt lịch 19h luôn")).contains("19:00");
        assertThat(sentAt("-" + g, "2026-12-16T19:00")).singleElement().asString().contains("phở");
        assertThat(sentAt("-" + g, "2026-12-16T19:05")).as("nhắc một lần").isEmpty();
    }

    @Test
    void pollClosesOnTime() {
        String g = fresh();
        group(g, "An", "vote xem lẩu hay phở");
        group(g, "Lan", "1");
        group(g, "An", "18h chốt");
        assertThat(sentAt("-" + g, "2026-12-16T17:59")).isEmpty();
        assertThat(sentAt("-" + g, "2026-12-16T18:00")).singleElement().asString().contains("Chốt: lẩu");
    }

    @Test
    void fundBalanceAlwaysMatchesItsEntries() {
        String g = fresh();
        group(g, "An", "quỹ đá bóng mỗi người 100k hạn 20/12");
        assertThat(group(g, "Lan", "em chuyển rồi ạ")).contains("Lan báo đã chuyển");
        assertThat(group(g, "Nam", "ok nhận được")).as("chỉ thủ quỹ xác nhận").isEmpty();
        assertThat(group(g, "An", "ok nhận được")).contains("100.000");
        assertThat(group(g, "Nam", "chi 50k mua nước")).contains("chỉ người giữ quỹ");
        group(g, "An", "Nam đóng rồi");
        assertThat(group(g, "An", "chi 150k thuê sân")).contains("Quỹ còn 50.000");
        assertThat(group(g, "An", "à 120k")).contains("Quỹ còn 80.000");
        group(g, "An", "Huy ứng trước 30k mua nước");
        assertThat(group(g, "An", "còn bao nhiêu")).as("ứng thì quỹ chưa trừ").contains("80.000");
        assertThat(group(g, "An", "hoàn cho Huy đi")).contains("50.000");
        assertThat(group(g, "Lan", "cho em xem lịch sử sửa")).contains("120.000", "ứng", "thuê sân");
        Long sum = db.queryForObject("select sum(case kind when 'PAYMENT' then amount when 'OPENING' then amount when 'ADVANCE' then 0 else -amount end) from team_fund_entry where status='DONE' and fund_id=(select max(id) from team_fund)", Long.class);
        assertThat(sum).isEqualTo(50_000L);
        assertThat(sentAt("-" + g, "2026-12-19T09:00")).singleElement().asString().contains("chưa đóng", "An");
        assertThat(sentAt("-" + g, "2026-12-19T15:00")).as("mỗi ngày nhắc một lần").isEmpty();
    }

    @Test
    void twoTreasuryWritesAtOnceKeepTheBalance() throws Exception {
        String g = fresh();
        group(g, "An", "quỹ lớp đang có 1tr");
        var errors = new ArrayList<Throwable>();
        var threads = new ArrayList<Thread>();
        for (int i = 0; i < 6; i++) threads.add(Thread.ofPlatform().unstarted(() -> {
            try {
                bot.handle(IncomingMessage.text(Channel.TELEGRAM, g + "-An", "-" + g, false, "An", "chi quỹ 100k mua nước").withSourceId(UUID.randomUUID().toString()));
            } catch (RuntimeException e) {
                errors.add(e);
            }
        }));
        threads.forEach(Thread::start);
        for (var t : threads) t.join();
        long written = db.queryForObject("select count(*) from team_fund_entry where kind='EXPENSE' and fund_id=(select max(id) from team_fund)", Long.class);
        assertThat(written + errors.size()).isEqualTo(6);
        assertThat(group(g, "An", "quỹ còn bao nhiêu")).contains(String.format(java.util.Locale.GERMANY, "%,d", 1_000_000 - written * 100_000));
    }

    @Test
    void groupListTracksWhoBoughtWhat() {
        String g = fresh();
        group(g, "An", "danh sách chung: sữa, trứng, gạo");
        assertThat(group(g, "Lan", "để em mua sữa")).contains("Lan nhận mua sữa");
        assertThat(group(g, "Nam", "mua trứng rồi")).contains("Nam", "Còn sữa, gạo");
        assertThat(group(g, "Lan", "mình cũng mua trứng rồi")).contains("Nam đã mua rồi");
        assertThat(group(g, "Lan", "xong hết phần mình")).contains("Còn gạo");
        assertThat(group(g, "An", "xóa danh sách")).contains("còn 1 món");
        assertThat(group(g, "An", "thôi")).contains("giữ nguyên");
        press(g, "An", "gạo");
        assertThat(group(g, "An", "còn thiếu gì")).contains("đủ hết");
    }

    @Test
    void privateSharedListGoesToMembersOnly() {
        String an = fresh();
        String lan = UUID.randomUUID().toString();
        String stranger = UUID.randomUUID().toString();
        say(an, "An", "danh sách chung với Lan: sữa, trứng");
        var code = CODE.matcher(say(an, "An", "mời thêm Lan"));
        assertThat(code.find()).isTrue();
        say(lan, "Lan", "vào ví " + code.group(1));
        assertThat(say(lan, "Lan", "xem danh sách chung của nhà")).contains("sữa", "trứng");
        say(lan, "Lan", "báo mình khi An thêm món");
        say(an, "An", "xem danh sách chung của nhà");
        say(an, "An", "thêm gạo");
        assertThat(telegram.last(lan).text()).contains("An vừa thêm gạo");
        say(an, "An", "cái này để danh sách riêng của mình thôi");
        assertThat(say(lan, "Lan", "còn thiếu gì")).doesNotContain("gạo");
        assertThat(say(stranger, "Lạ", "xem danh sách chung của nhà")).contains("Chưa có món nào").doesNotContain("▫️");
    }
}
