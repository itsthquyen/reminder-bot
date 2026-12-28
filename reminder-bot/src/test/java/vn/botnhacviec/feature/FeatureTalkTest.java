package vn.botnhacviec.feature;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.dto.FeatureActed;
import vn.botnhacviec.feature.dto.FeatureFailed;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.GroupTalkPlayer;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.support.TalkEvents;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Chấm bot trên bộ hội thoại của từng tính năng (corpus/features). Mỗi tính năng khoảng 1.100 đoạn.
 * Mặc định chỉ chạy một phần nhỏ của mỗi tính năng đã làm. Đo đủ: -Dfeature.ids=18,01 -Dfeature.step=1
 */
@Import(FeatureTalkTest.Ear.class)
class FeatureTalkTest extends FlowTestBase {

    private static final Path CORPUS = Path.of("src/test/resources/corpus/features");
    private static final Path SCORES = Path.of("src/test/resources/corpus/feature-scores.txt");
    private static final Path REPORT = Path.of("target/feature-report.tsv");
    private static final Instant START = Instant.parse("2026-12-16T03:00:00Z");
    private static final Pattern FIELD = Pattern.compile("(?:^| )(\\w+)=");
    private static final Pattern READ_ONLY = Pattern.compile(".*(?:QUERY|LIST|REPORT|STATUS|HELP|SHOW|STOCK|HISTORY|COMPARE|EXPLAIN|BALANCE|LINK)$|ASK|GUESS_ASK|NONE|ACK|COMMAND|UNSUPPORTED");
    private static final Map<String, String> CORE = Map.of("EXPENSE_ADD", "S", "INCOME_ADD", "S", "REMINDER_ADD", "R",
            "NOTE_ADD", "N", "DEBT_ADD", "D", "DEBT_PAY", "D");
    /** Câu thật chỉ có nhãn chung: chấp nhận mọi việc hợp lý. */
    private static final Map<String, String> ANY_OF = Map.of("LIST_ADD_OR_CREATE", "S\\w+_(?:ADD|LIST_CREATE|CREATE)|ASK",
            "LIST_REMOVE_OR_ASK", "S\\w+_(?:REMOVE|CLEAR)|ASK", "LIST_QUERY", "S\\w+_LIST");
    /** Bot nói chưa hiểu hoặc chỉ hướng dẫn chung thì không tính là làm đúng, dù có nhắc tới từ khóa. */
    private static final Pattern NOT_UNDERSTOOD = Pattern.compile("🤔(?! Mình không thấy bạn lưu)|chưa làm được|không tạo hay thay đổi|Muốn được nhắc, bạn nhắn");
    /** Việc do bộ xử lý có sẵn làm: nhận ra qua câu trả lời. */
    private static final Map<String, Pattern> BY_REPLY = Map.ofEntries(
            Map.entry("AGENDA_QUERY", Pattern.compile("📅|📋|📭|⏰|lịch nào")),
            Map.entry("CLOCK_QUERY", Pattern.compile("🕐|🕒|📅|Bây giờ|Hôm nay là")),
            Map.entry("WEATHER_QUERY", Pattern.compile("thời tiết|°")),
            Map.entry("NEWS_QUERY", Pattern.compile("tin tức|📰")),
            Map.entry("REMINDER_CANCEL", Pattern.compile("không có gì để hủy|hủy lời nhắc|Đã hủy|xác nhận xóa|muốn hủy|muốn xóa")),
            Map.entry("REMINDER_ADD", Pattern.compile("Nhắn “ừ” để đặt|lúc nào|chọn giờ|lúc mấy giờ")),
            Map.entry("NOTE_QUERY", Pattern.compile("🔎|không thấy bạn lưu|📝")),
            Map.entry("DEBT_QUERY", Pattern.compile("[Nn]ợ")),
            Map.entry("DEBT_PAY", Pattern.compile("Xác nhận (?:nhận lại|đã trả|trả)")),
            Map.entry("REPORT_TOTAL", Pattern.compile("📊")),
            Map.entry("REPORT_LARGEST", Pattern.compile("lớn nhất|📊|Chưa có khoản")),
            Map.entry("REPORT_CATEGORY", Pattern.compile("📊")),
            Map.entry("REPORT_AVERAGE", Pattern.compile("trung bình")),
            Map.entry("BUDGET_SET", Pattern.compile("[Hh]ạn mức")),
            Map.entry("BUDGET_SAVE", Pattern.compile("Đã lưu hạn mức")),
            Map.entry("BUDGET_QUERY", Pattern.compile("Ngân sách|[Hh]ạn mức")),
            Map.entry("BUDGET_LIST", Pattern.compile("Ngân sách|[Hh]ạn mức")),
            Map.entry("BUDGET_CHECK", Pattern.compile("Ngân sách|[Hh]ạn mức")),
            Map.entry("BUDGET_WHAT_IF", Pattern.compile("[Mm]ô phỏng")),
            Map.entry("DATE_COUNT", Pattern.compile("Còn \\d+ ngày")),
            Map.entry("WALLET_BALANCE", Pattern.compile("Chưa có ví|(?:^|\\s)[Vv]í (?!dụ)")),
            Map.entry("EXPENSE_DELETE", Pattern.compile("[Đđ]ã xóa|[Xx]óa khoản|xoá")),
            Map.entry("EXPENSE_EDIT", Pattern.compile("Đổi #|[Đđ]ã sửa|[Đđ]ồng ý")),
            Map.entry("EXPENSE_CATEGORY", Pattern.compile("nhóm|danh mục")),
            Map.entry("CONTEXT_FORGET", Pattern.compile("quên ngữ cảnh")),
            Map.entry("LOGIN_LINK", Pattern.compile("dashboard|đăng nhập")));
    private static final String[][] TABLES = {{"R", "reminder"}, {"N", "note"}, {"S", "spending_entry"}, {"D", "debt_event"}, {"H", "household_entry"}};

    /** Nghe việc mà tính năng vừa làm. */
    static class Ear {
        private final List<FeatureResult> heard = new ArrayList<>();

        private final List<String> failures = new ArrayList<>();

        @EventListener
        void on(FeatureActed acted) {
            heard.add(acted.result());
        }

        @EventListener
        void on(FeatureFailed failed) {
            failures.add(failed.kind() + ": " + failed.error());
        }
    }

    private enum Verdict {RIGHT, MISSED, WRONG, SKIPPED}

    @Autowired private JdbcTemplate db;
    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    @Autowired private Ear ear;
    @Autowired private TalkEvents events;

    @Test
    void featuresKeepTheirScores() throws Exception {
        int step = Integer.getInteger("feature.step", 11);
        int offset = Integer.getInteger("feature.offset", 0);
        var wanted = System.getProperty("feature.ids", "");
        var report = new ArrayList<String>();
        var regressions = java.util.Set.of("01-0672","01-0870","01-1002","04-0210","07-0584","07-0980","08-0056","08-0903","10-0210","10-0254","11-0485","11-1046","12-0694","12-0815","14-0111","14-0496","14-1035","15-0188","17-0727","18-0177","25-0254","29-0540");
        var broken = new ArrayList<String>();
        var tooLow = new ArrayList<String>();
        for (var entry : scores().entrySet()) {
            if (!wanted.isEmpty() && !List.of(wanted.split(",")).contains(entry.getKey())) continue;
            var open = new int[Verdict.values().length];
            var sealed = new int[Verdict.values().length];
            int index = 0;
            for (String line : lines(entry.getKey())) {
                if (index++ % step != offset) continue;
                String[] c = line.split("\\|", -1);
                boolean held = c[3].equals("cất riêng");
                var verdict = play(c, held ? null : report);
                if(regressions.contains(c[0]) && verdict!=Verdict.RIGHT) broken.add(c[0]+" "+verdict);
                (held ? sealed : open)[verdict.ordinal()]++;
            }
            System.out.printf("FEATURE %s mở: đúng %d, chưa hiểu %d, ghi sai %d, bỏ qua %d · cất riêng: đúng %d, chưa hiểu %d, ghi sai %d, bỏ qua %d%n",
                    entry.getKey(), open[0], open[1], open[2], open[3], sealed[0], sealed[1], sealed[2], sealed[3]);
            check(entry.getKey(), entry.getValue(), open, sealed, tooLow);
        }
        Files.write(REPORT, report);
        assertThat(ear.failures).isEmpty();
        assertThat(broken).as("22 tình huống từng ghi sai").isEmpty();
        if (wanted.isEmpty()) assertThat(tooLow).isEmpty();
    }

    private static void check(String id, int[] least, int[] open, int[] sealed, List<String> tooLow) {
        if (percent(open) < least[0]) tooLow.add(id + " phần mở chỉ đúng " + percent(open) + "%");
        if (percent(sealed) < least[1]) tooLow.add(id + " phần cất riêng chỉ đúng " + percent(sealed) + "%");
    }

    private static int percent(int[] n) {
        int all = n[0] + n[1] + n[2];
        return all == 0 ? 100 : 100 * n[0] / all;
    }

    private Verdict play(String[] c, List<String> report) {
        clock.set(START);
        String chat = UUID.randomUUID().toString();
        String[] turns = c[5].split(" >> ");
        Map<String, Long> before = Map.of();
        var talk = new GroupTalkPlayer(bot, telegram, chat, c[5]);
        if (talk.inGroup()) talk.introduce();
        else send(chat, "chào");
        for (int i = 0; i < turns.length; i++) {
            if (i == turns.length - 1) {
                before = counts(chat);
                talk.lastTurn();
                ear.heard.clear();
            }
            if (turns[i].startsWith("~")) {
                if (!events.happen(chat, turns[i].substring(1))) return Verdict.SKIPPED;
            } else if (talk.inGroup()) talk.say(turns[i]);
            else if (turns[i].startsWith("[gửi file ")) events.sendFile(chat, turns[i]);
            else if (turns[i].startsWith("[")) return Verdict.SKIPPED;
            else send(chat, turns[i]);
        }
        // Chuyển cho bộ xử lý có sẵn thì chấm theo việc bộ đó làm được
        var acted = ear.heard.isEmpty() || ear.heard.getLast().action().equals("COMMAND") ? null : ear.heard.getLast();
        String reply = talk.inGroup() ? talk.reply() : telegram.last(chat).text();
        var verdict = judge(c[6], acted, reply, before, counts(chat));
        if (report != null && verdict != Verdict.RIGHT) report.add(String.join("\t", verdict.name(), c[0], c[5], c[6],
                acted == null ? "-" : acted.action() + " " + acted.fields(), reply.replaceAll("\\s+", " ")));
        return verdict;
    }

    private void send(String chat, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
    }

    private static Verdict judge(String expected, FeatureResult acted, String reply, Map<String, Long> before, Map<String, Long> after) {
        String action = expected.split(" ")[0];
        String grew = after.keySet().stream().filter(k -> after.get(k) > before.getOrDefault(k, 0L)).reduce("", String::concat);
        if (acted == null && grew.isEmpty() && BY_REPLY.containsKey(action) && BY_REPLY.get(action).matcher(reply).find()
                && !NOT_UNDERSTOOD.matcher(reply).find()) return Verdict.RIGHT;
        String core = CORE.get(action);
        // Khoản ghi vào ví chung nằm ở bảng riêng; câu không nói rõ ví nào thì cả hai đều đúng
        if (action.equals("EXPENSE_ADD") && grew.equals("H") && !expected.contains("wallet=personal")) return Verdict.RIGHT;
        if (action.equals("EXPENSE_ADD") && expected.contains("wallet=v")) core = "H";
        if (core != null) return grew.equals(core) ? Verdict.RIGHT : grew.isEmpty() && (acted == null || READ_ONLY.matcher(acted.action()).matches()) ? Verdict.MISSED : Verdict.WRONG;
        if (List.of("NONE", "ASK", "ACK", "UNSUPPORTED", "NOTE_OR_NONE", "JOURNAL_OR_ASK").contains(action)) {
            if (!grew.isEmpty() && !(action.equals("NOTE_OR_NONE") && grew.equals("N"))) return Verdict.WRONG;
            return acted == null || READ_ONLY.matcher(acted.action()).matches() || acted.action().equals(action) ? Verdict.RIGHT : Verdict.WRONG;
        }
        if (ANY_OF.containsKey(action)) {
            // Danh bạ, danh sách nhạc… bot không có: hỏi lại là đúng
            if (acted == null) return !grew.isEmpty() ? Verdict.WRONG : action.endsWith("_OR_ASK") ? Verdict.RIGHT : Verdict.MISSED;
            return acted.action().matches(ANY_OF.get(action)) ? Verdict.RIGHT : READ_ONLY.matcher(acted.action()).matches() ? Verdict.MISSED : Verdict.WRONG;
        }
        if (acted == null) return grew.isEmpty() ? Verdict.MISSED : Verdict.WRONG;
        if (!acted.action().equals(action)) return READ_ONLY.matcher(acted.action()).matches() && grew.isEmpty() ? Verdict.MISSED : Verdict.WRONG;
        for (var field : fields(expected).entrySet()) {
            String got = acted.fields().get(field.getKey());
            if (got != null && !same(got, field.getValue()) && !(field.getKey().equals("category") && sameCategory(got, field.getValue()))) return Verdict.WRONG;
        }
        return Verdict.RIGHT;
    }

    /** Hạn mức và báo cáo tính theo nhóm lớn: “cà phê” nằm trong “Ăn uống”. */
    private static boolean sameCategory(String got, String wanted) {
        var a = ExpenseCategory.find(ChatLanguage.fold(got));
        var b = ExpenseCategory.find(ChatLanguage.fold(wanted));
        return a != null && b != null && a.group().equals(b.group());
    }

    private static boolean same(String got, String wanted) {
        String a = amount(ChatLanguage.fold(got).replaceAll("[^a-z0-9.,:/-]+", " ").strip());
        String b = ChatLanguage.fold(wanted).replaceAll("[^a-z0-9.,:/-]+", " ").strip();
        return a.equals(b) || a.startsWith(b + " ") || a.matches("\\d+\\.0+") && a.replaceFirst("\\.0+$", "").equals(b);
    }

    /** “nửa ký” → 0.5kg, “một vỉ” → 1, để so số lượng nói theo nhiều cách. */
    private static String amount(String text) {
        String s = text.replaceFirst("^nua ", "0.5 ").replaceFirst("^mot ", "1 ").replaceFirst("^hai ", "2 ").replaceFirst("^ba ", "3 ");
        if (!s.matches("[\\d.]+ ?(?:hop|goi|chai|vi|qua|kg|ky|ki)")) return text;
        return s.replaceFirst(" ?(?:kg|ky|ki)$", "kg").replaceFirst(" ?(?:hop|goi|chai|vi|qua)$", "");
    }

    private static Map<String, String> fields(String expected) {
        var out = new LinkedHashMap<String, String>();
        var match = FIELD.matcher(expected);
        String name = null;
        int from = 0;
        while (match.find()) {
            if (name != null) out.put(name, expected.substring(from, match.start()));
            name = match.group(1);
            from = match.end();
        }
        if (name != null) out.put(name, expected.substring(from));
        return out;
    }

    private Map<String, Long> counts(String chat) {
        var user = db.queryForList("select user_id from channel_account where external_user_id=?", Long.class, chat);
        var out = new TreeMap<String, Long>();
        for (var t : TABLES) out.put(t[0], user.isEmpty() ? 0L : db.queryForObject("select count(*) from " + t[1] + " where " + (t[0].equals("H") ? "created_by" : "user_id") + "=?", Long.class, user.getFirst()));
        return out;
    }

    private static List<String> lines(String id) throws Exception {
        try (var files = Files.list(CORPUS)) {
            Path file = files.filter(p -> p.getFileName().toString().startsWith(id + "-")).findFirst().orElseThrow();
            return Files.readAllLines(file).stream().filter(l -> l.startsWith(id + "-")).toList();
        }
    }

    /** Điểm phải giữ của các tính năng đã làm: mã|phần mở %|cất riêng %. */
    private static Map<String, int[]> scores() throws Exception {
        var out = new TreeMap<String, int[]>();
        for (String line : Files.readAllLines(SCORES)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] c = line.split("\\|");
            out.put(c[0], new int[]{Integer.parseInt(c[1].strip()), Integer.parseInt(c[2].strip())});
        }
        return out;
    }
}
