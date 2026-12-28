package vn.botnhacviec.account;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.account.constants.PersonalTables;
import vn.botnhacviec.account.service.PersonalDataService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.support.RowFiller;
import vn.botnhacviec.user.service.UserService;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Mọi bảng có dữ liệu cá nhân đều phải tải về được, xóa sạch được và đi theo khi gộp hai tài khoản. */
class PersonalDataCoverageTest extends FlowTestBase {

    /** Bảng cũ trỏ tới người dùng theo cột khác user_id; phần xóa tài khoản xử lý từng bảng một. */
    private static final Set<String> HANDLED_ELSEWHERE = Set.of("workspace.owner_id", "task.created_by", "task.assignee_id", "share_link.created_by");
    private static final Pattern INVITE = Pattern.compile("\\b([A-Z0-9]{8})\\b");

    @Autowired private JdbcTemplate db;
    @Autowired private CryptoService crypto;
    @Autowired private UserService users;
    @Autowired private PersonalDataService personal;
    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;

    private RowFiller filler;
    private final Set<Long> met = new HashSet<>();

    @BeforeEach
    void ready() {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        filler = new RowFiller(db, crypto);
    }

    /** Các dòng mẫu không phải dữ liệu thật nên không để lại cho test khác đọc phải. */
    @AfterEach
    void leaveNothingBehind() {
        met.stream().filter(uid -> count("app_user", "id", uid) > 0).forEach(personal::erase);
    }

    private long person(String chat, String name) {
        long id = users.resolve(Channel.TELEGRAM, chat, chat, name).user().getId();
        met.add(id);
        return id;
    }

    private String say(String chat, String name, String text) {
        clock.advance(Duration.ofSeconds(3));
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, name, text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    private String group(String chat, String name, String text) {
        clock.advance(Duration.ofSeconds(3));
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat + name, "-" + chat, false, name, text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last("-" + chat).text();
    }

    private long count(String table, String column, long uid) {
        return db.queryForObject("select count(*) from " + table + " where " + column + "=?", Long.class, uid);
    }

    private String exported(long uid) throws IOException {
        var out = new ByteArrayOutputStream();
        personal.export(uid, out);
        try (var zip = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry())
                if (entry.getName().equals("account.json")) return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
        }
        throw new AssertionError("thiếu account.json");
    }

    @Test
    void everyTablePointingAtAUserIsDeclared() {
        Set<String> declared = PersonalTables.OWNED.stream().map(t -> t.table() + ".user_id").collect(Collectors.toSet());
        PersonalTables.CORE.forEach(t -> declared.add(t + ".user_id"));
        PersonalTables.SHARED.forEach((table, columns) -> columns.forEach(c -> declared.add(table + "." + c)));
        declared.addAll(HANDLED_ELSEWHERE);
        var missing = filler.pointingAt("app_user").stream().filter(r -> !r.cascades()).map(r -> r.table() + "." + r.column()).filter(r -> !declared.contains(r)).toList();
        assertThat(missing).as("bảng mới có dữ liệu người dùng phải khai trong PersonalTables").isEmpty();
        assertThat(PersonalTables.EXPORT.keySet()).containsAll(PersonalTables.OWNED.stream().map(PersonalTables.Owned::table).toList());
    }

    @Test
    void oneRowInEveryTableIsExportedThenErased() throws IOException {
        long mine = person(UUID.randomUUID().toString(), "An");
        long other = person(UUID.randomUUID().toString(), "Bình");
        for (var t : PersonalTables.OWNED) for (long uid : List.of(mine, other)) if (count(t.table(), "user_id", uid) == 0) filler.insert(t.table(), uid);
        String file = exported(mine);
        for (var t : PersonalTables.OWNED) assertThat(file).as(t.table()).contains("\"" + t.table() + "\":[{").doesNotContain("\"" + t.table() + "\":[]");
        assertThat(file).as("mã bí mật không nằm trong tệp").doesNotContain("token_hash", "token_enc", "\"token\"", "\"secret\"", "code_hash");
        personal.erase(mine);
        for (var t : PersonalTables.OWNED) {
            assertThat(count(t.table(), "user_id", mine)).as("còn sót " + t.table()).isZero();
            assertThat(count(t.table(), "user_id", other)).as("xóa nhầm " + t.table()).isPositive();
        }
        assertThat(count("app_user", "id", mine)).as("không còn gì chung nên xóa hẳn hàng tài khoản").isZero();
    }

    @Test
    void mergedAccountsKeepEverything() {
        String oldChat = UUID.randomUUID().toString();
        String newChat = UUID.randomUUID().toString();
        long to = person(oldChat, "An");
        long from = person(newChat, "An Zalo");
        for (var t : PersonalTables.OWNED) if (count(t.table(), "user_id", from) == 0) filler.insert(t.table(), from);
        // Hai bên cùng có một dòng ở bảng mỗi người chỉ được một dòng: giữ của tài khoản đích.
        for (var t : PersonalTables.OWNED) if (!t.many()) filler.insert(t.table(), to);
        merge(to, newChat);
        for (var t : PersonalTables.OWNED) {
            assertThat(count(t.table(), "user_id", from)).as("chưa chuyển " + t.table()).isZero();
            assertThat(count(t.table(), "user_id", to)).as(t.table()).isPositive();
            if (!t.many()) assertThat(count(t.table(), "user_id", to)).as("trùng " + t.table()).isOne();
        }
    }

    private void merge(long to, String newChat) {
        users.redeemLinkCode(users.createLinkCode(to), users.resolve(Channel.TELEGRAM, newChat, newChat, "An Zalo"));
    }

    @Test
    void mergedPersonIsStillUnderstood() {
        String oldChat = UUID.randomUUID().toString();
        String newChat = UUID.randomUUID().toString();
        say(oldChat, "An", "nhật ký: sáng đi bộ");
        say(newChat, "An Zalo", "nhật ký: tối đọc sách");
        say(newChat, "An Zalo", "hộ chiếu để trong ngăn kéo tủ gỗ");
        say(newChat, "An Zalo", "huyết áp 128/82");
        say(newChat, "An Zalo", "học toán thứ 2 lúc 7h phòng B203");
        merge(person(oldChat, "An"), newChat);
        for (String chat : List.of(oldChat, newChat)) {
            assertThat(say(chat, "An", "hôm nay mình viết gì")).contains("sáng đi bộ", "tối đọc sách");
            assertThat(say(chat, "An", "hộ chiếu để đâu")).contains("ngăn kéo tủ gỗ");
            assertThat(say(chat, "An", "huyết áp gần đây")).contains("128/82");
            assertThat(say(chat, "An", "thứ 2 học gì")).contains("toán", "B203");
        }
    }

    @Test
    void sharedMoneyStaysCorrectButTheNameIsGone() throws IOException {
        String an = UUID.randomUUID().toString();
        String lan = UUID.randomUUID().toString();
        say(an, "Tuệ Nhi", "tạo ví gia đình");
        say(an, "Tuệ Nhi", "tiền chợ 200k");
        var code = INVITE.matcher(say(an, "Tuệ Nhi", "cho mình mã mời"));
        assertThat(code.find()).isTrue();
        assertThat(say(lan, "Lan", "vào ví " + code.group(1))).contains("ví gia đình");
        say(lan, "Lan", "tiền điện 300k ví chung");
        long gone = person(an, "Tuệ Nhi");
        long stays = person(lan, "Lan");
        assertThat(exported(gone)).contains("tiền chợ").doesNotContain("tiền điện");

        personal.erase(gone);
        assertThat(db.queryForObject("select sum(amount) from household_entry e join household_member m on m.household_id=e.household_id where m.user_id=?", Long.class, stays)).as("số tiền của ví giữ nguyên").isEqualTo(500_000L);
        assertThat(count("household", "owner_id", stays)).as("người còn lại thành chủ ví").isOne();
        assertThat(count("household_member", "user_id", gone)).isZero();
        assertThat(say(lan, "Lan", "tháng này ai chi nhiều hơn")).doesNotContain("Tuệ Nhi").contains("Thành viên đã xóa");
        for (String ask : List.of("khoản nào mới nhất", "chia đều thì ai phải bù ai", "ví chung còn bao nhiêu")) assertThat(say(lan, "Lan", ask)).as(ask).doesNotContain("Tuệ Nhi");
        assertThat(db.queryForObject("select display_name from app_user where id=?", String.class, gone)).isEqualTo("Thành viên đã xóa");

        personal.erase(stays);
        assertThat(count("household", "owner_id", stays)).as("người cuối cùng xóa thì ví cũng hết").isZero();
        assertThat(count("household_entry", "created_by", gone)).isZero();
    }

    @Test
    void groupFundSurvivesItsTreasurer() {
        String chat = UUID.randomUUID().toString();
        for (String name : List.of("Tuệ Nhi", "Huy", "Lan")) group(chat, name, "/help");
        group(chat, "Tuệ Nhi", "lập quỹ liên hoan mỗi người 200k");
        group(chat, "Tuệ Nhi", "Huy đóng rồi");
        group(chat, "Tuệ Nhi", "tạo bình chọn ăn gì: lẩu, nướng");
        long gone = person(chat + "Tuệ Nhi", "Tuệ Nhi");
        long huy = person(chat + "Huy", "Huy");
        assertThat(count("team_fund", "treasurer_id", gone)).isOne();
        personal.erase(gone);
        assertThat(count("team_fund", "treasurer_id", gone)).as("quỹ có người giữ mới").isZero();
        assertThat(count("team_fund_member", "user_id", huy)).isOne();
        assertThat(count("team_poll", "created_by", gone)).as("bình chọn của nhóm vẫn còn").isOne();
        assertThat(group(chat, "Huy", "quỹ còn bao nhiêu")).contains("200.000").doesNotContain("Tuệ Nhi");
        assertThat(group(chat, "Huy", "ai chưa đóng")).doesNotContain("Tuệ Nhi");
    }
}
