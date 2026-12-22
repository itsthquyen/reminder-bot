package vn.botnhacviec.conversation;

import org.springframework.stereotype.Component;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.VnFormat;
import vn.botnhacviec.conversation.constants.PlainTalkMessages;
import vn.botnhacviec.conversation.constants.PlainTalkPatterns;
import vn.botnhacviec.conversation.utils.PlainTalkDetector;
import vn.botnhacviec.parser.*;
import vn.botnhacviec.reminder.Reminder;
import vn.botnhacviec.reminder.ReminderService;
import vn.botnhacviec.spending.OrganizerChat;
import vn.botnhacviec.spending.SpendingService;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.user.UserService.UserContext;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lớp hiểu câu đời thường, đứng trước các bộ xử lý. Việc chính là dịch câu sang lệnh mà bot đã hiểu, nên mọi quy tắc
 * kiểm tra quyền, xem trước và xác nhận phía sau vẫn giữ nguyên. Chỉ trả lời trực tiếp khi câu không ghi dữ liệu,
 * hoặc khi sửa đúng mục vừa tạo.
 */
@Component
class Everyday {
    /** text khác null: dùng câu này thay câu gốc. reply khác null: trả lời luôn. Cả hai null: không có gì để làm. */
    record Step(String text, vn.botnhacviec.channel.OutgoingMessage reply) {
        static final Step NONE = new Step(null, null);
        static Step say(String reply) { return new Step(null, vn.botnhacviec.channel.OutgoingMessage.of(reply)); }
        static Step as(String text) { return new Step(text, null); }
    }
    /** Mục vừa tạo hoặc vừa sửa trong chat này. last: R lịch, S thu chi, D nợ. */
    record Recent(Long reminder, Long entry, Long note, String last, long at) {}
    /** Chủ đề vừa hỏi: Q thu chi, A lịch, W thời tiết, T tin tức, B ngân sách, G bản tin. */
    record Topic(String kind, String detail) {}
    /** Một lựa chọn bot đưa ra khi chưa rõ ý: chữ trên nút và câu sẽ chạy khi chọn. */
    record Option(String label, String text) {}
    /** template: câu có chỗ trống {} để điền ngày giờ người dùng tự gõ. */
    record Options(String token, List<Option> items, String template) {}
    record Waiting(String content) {}
    /** Các khoản vừa lưu trong cùng một lần đồng ý. */
    record Batch(List<Long> ids) {}
    /** Giá vừa nghe nhưng chưa ghi, để hiểu câu "mình cũng mua cái áo đó rồi". */
    record Price(String label, String amount) {}
    record Prices(List<Price> items) {}
    /** Các lời nhắc vừa gửi trong ít phút gần đây. */
    record Fired(List<Long> ids, long at) {}
    /** Câu có ngày giờ nhưng không có từ "nhắc": bot đề nghị đặt lịch, chỉ đặt khi người dùng đồng ý. */
    record Proposed(String text, String task, String at) {}

    private static final long RECENT = -20, WAITING = -21, BATCH = -22, PRICES = -23, BUYING = -24, PROPOSED = -25, TOPIC = -26, OPTIONS = -27, FIRED = -28;
    private static final String F = "(?iuU)";
    private static final String ME = "(?:(?:toi|minh|tui|t|to|em|tau|choa|mk) )";
    static final String AMT = "(\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))(?![\\p{L}\\d]))";
    static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern HEAD = Pattern.compile(F + "^(?:(?:à mà|ờ thì|ừ thì|thì là|ê|này|ơ|ờ|ừm|à ừ|bot ơi|ad ơi)[, ]+)+");
    private static final Pattern TAIL = Pattern.compile(F + "(?:[, ]+(?:nhé|nha|nhá|nhe|nghen|hen|hí|hè|hỉ|(?-i:hà)|nè|nì|ạ|nhỉ|nhở|vậy|ta|ha|giùm mình|giúp mình|giúp tôi|hộ mình|dùm mình|với|luôn|đi bạn|bot ơi|đó))+$");

    private final ConversationFocus focus;
    private final ReminderService reminders;
    final VietnameseTimeParser parser;
    private final SpendingService spending;
    final OrganizerChat organizer;
    final ChatEdits edits;
    private final FollowUp follow;
    final ChatPlans plans;
    private final TimeProvider time;

    Everyday(ConversationFocus focus, ReminderService reminders, VietnameseTimeParser parser, SpendingService spending,
             OrganizerChat organizer, ChatEdits edits, ChatPlans plans, TimeProvider time) {
        this.focus = focus;
        this.reminders = reminders;
        this.parser = parser;
        this.spending = spending;
        this.organizer = organizer;
        this.edits = edits;
        this.plans = plans;
        this.time = time;
        this.follow = new FollowUp(this, spending, reminders);
    }

    // ------------------------------------------------------------------ mục vừa làm

    void touchedReminder(long account, long id) {
        var old = recent(account);
        remember(account, new Recent(id, old.entry(), old.note(), "R", time.now().getEpochSecond()), 1800);
    }

    private void remember(long account, Recent recent, long seconds) {
        focus.clear(account, TOPIC);
        focus.put(account, RECENT, recent, time.now().getEpochSecond() + seconds);
    }

    /** Bot vừa nhắc: "xong rồi", "15 phút nữa nhắc lại" sẽ nói về việc này. */
    @org.springframework.context.event.EventListener
    public void reminded(vn.botnhacviec.reminder.ReminderSent sent) {
        long now = time.now().getEpochSecond();
        var before = focus.get(sent.accountId(), FIRED, Fired.class);
        var ids = new ArrayList<Long>(before == null || now - before.at() > 600 ? List.of() : before.ids());
        ids.remove(sent.reminderId());
        ids.add(sent.reminderId());
        focus.put(sent.accountId(), FIRED, new Fired(List.copyOf(ids), now), now + 6 * 3600);
        var old = recent(sent.accountId());
        remember(sent.accountId(), new Recent(sent.reminderId(), old.entry(), old.note(), "F", time.now().getEpochSecond()), 6 * 3600);
    }

    /** Các lời nhắc vừa gửi mà người dùng chưa trả lời. */
    List<Long> fired(long account) {
        var f = focus.get(account, FIRED, Fired.class);
        return f == null ? List.of() : f.ids();
    }

    void answered(long account, long id) {
        var f = focus.get(account, FIRED, Fired.class);
        if (f == null) return;
        var left = f.ids().stream().filter(x -> x != id).toList();
        if (left.isEmpty()) focus.clear(account, FIRED);
        else focus.put(account, FIRED, new Fired(left, f.at()), time.now().getEpochSecond() + 6 * 3600);
    }

    void touchedNotes(long account, List<Long> ids) {
        var old = recent(account);
        remember(account, new Recent(old.reminder(), old.entry(), ids.size() == 1 ? ids.getFirst() : null, "N", time.now().getEpochSecond()), 1800);
    }

    void topic(long account, String kind, String detail) {
        focus.put(account, TOPIC, new Topic(kind, detail == null ? "" : detail), time.now().getEpochSecond() + 900);
    }

    Topic topic(long account) { return focus.get(account, TOPIC, Topic.class); }

    /** Đưa các lựa chọn: bấm nút, nhắn số thứ tự, hoặc nhắn tên lựa chọn đều được. */
    vn.botnhacviec.channel.OutgoingMessage ask(long account, String question, String template, Option... options) {
        String token = Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(1L << 40), 36);
        focus.put(account, OPTIONS, new Options(token, List.of(options), template), time.now().getEpochSecond() + 600);
        var rows = new ArrayList<List<vn.botnhacviec.channel.OutgoingMessage.Button>>();
        for (int i = 0; i < options.length; i++) rows.add(List.of(new vn.botnhacviec.channel.OutgoingMessage.Button(options[i].label().length() > 40 ? options[i].label().substring(0, 39) + "…" : options[i].label(), "opt:" + token + ":" + i)));
        return new vn.botnhacviec.channel.OutgoingMessage(question + "\nBấm chọn, hoặc nhắn số từ 1 đến " + options.length + ".", rows);
    }

    /** Câu ứng với nút vừa bấm, null nếu nút đã cũ. */
    String option(long account, String data) {
        var o = focus.get(account, OPTIONS, Options.class);
        String[] p = data.split(":");
        if (o == null || p.length != 3 || !p[1].equals(o.token()) || !p[2].matches("\\d") || Integer.parseInt(p[2]) >= o.items().size()) return null;
        focus.clear(account, OPTIONS);
        return o.items().get(Integer.parseInt(p[2])).text();
    }

    private static final Pattern PICK = Pattern.compile("^(?:(?:chon|lay|lua chon|phuong an|so|muc|y|cau) )*(?:cai (?:so |thu )?)?(\\d{1,2}|mot|nhat|hai|ba|bon|tu|nam|dau tien|dau|giua|cuoi cung|cuoi)(?: di| nhe| nha| do)*$");

    private Step pick(UserContext ctx, long account, Options o, String raw) {
        String f = ChatLanguage.fold(raw).replaceFirst("[.!?]+$", "").strip();
        int n = o.items().size();
        var m = PICK.matcher(f);
        if (m.matches()) {
            int i = switch (m.group(1)) { case "mot", "nhat", "dau", "dau tien" -> 1; case "hai" -> 2; case "ba" -> 3; case "bon", "tu" -> 4; case "nam" -> 5; case "giua" -> (n + 1) / 2; case "cuoi", "cuoi cung" -> n; default -> Integer.parseInt(m.group(1)); };
            if (i >= 1 && i <= n) return run(ctx, o.items().get(i - 1).text());
            focus.put(account, OPTIONS, o, time.now().getEpochSecond() + 600);
            return Step.say("Không có lựa chọn " + m.group(1) + ". Bạn chọn từ 1 đến " + n + " nhé, hoặc nhắn “thôi”.");
        }
        if (f.matches("(?:khong phai|khong|ko)(?: phai)?(?: cai)?(?: nao)?(?: ca| het)?|thoi(?: khoi)?|khoi|ke(?: di)?|bo qua|huy|khong can")) {
            spending.clear(account);
            return Step.say("Được, mình bỏ qua, chưa ghi hay đặt gì cả.");
        }
        int spend = -1, earn = -1;
        for (int i = 0; i < n; i++) if (o.items().get(i).label().startsWith("💸 Chi")) spend = i; else if (o.items().get(i).label().startsWith("💰 Thu")) earn = i;
        if (spend >= 0 && earn >= 0) {
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:chi|tien ra|tra|tra cho ho|chi ra|minh tra|dua ho)(?: do| ra| nhe| nha| di| thoi)*")) return run(ctx, o.items().get(spend).text());
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:thu|tien vao|nhan|nhan duoc|duoc nhan|ho dua(?: minh)?|thu vao)(?: do| vao| nhe| nha| di| thoi)*")) return run(ctx, o.items().get(earn).text());
        }
        var named = o.items().stream().filter(x -> f.length() >= 3 && ChatLanguage.fold(x.label()).replaceAll("[^a-z0-9/: ]", "").strip().concat(" ").startsWith(f + " ") && !f.matches("thu [2-7]")).toList();
        if (named.size() == 1) return run(ctx, named.getFirst().text());
        if (o.template() != null && f.matches("(?:ngay |hom )?(?:hom )?(?:qua|kia|nay|\\d{1,2}(?:/\\d{1,2})?|\\d{1,2}/\\d{1,2}/\\d{4})")) return run(ctx, o.template().replace("{}", raw.strip()));
        return null;
    }

    private Step run(UserContext ctx, String text) {
        var step = early(ctx, text);
        return step.equals(Step.NONE) ? Step.as(text) : step;
    }

    /** Các khoản vừa lưu cùng lúc mà vẫn còn trong sổ. */
    List<SpendingService.EntryView> batch(long account, List<SpendingService.EntryView> latest) {
        var b = focus.get(account, BATCH, Batch.class);
        return b == null ? List.of() : latest.stream().filter(e -> b.ids().contains(e.id())).toList();
    }

    static LocalTime eventTime(Reminder r, AppUser user) { return at(r, user).toLocalTime(); }

    static boolean bareAmount(String raw) {
        String f = ChatLanguage.fold(MoneyWords.expand("chi " + raw.strip())).replaceFirst("^chi ", "").replaceAll("[.!?]+$", "").strip();
        return Pattern.compile(AMT).matcher(f).matches();
    }

    /** Số tiền duy nhất trong câu nếu ngoài nó chỉ còn từ đệm. */
    static String amountOnly(String s, FollowUp.Words fill, String more) {
        String spoken = MoneyWords.expand(s);
        var m = Pattern.compile(AMT).matcher(ChatLanguage.fold(spoken));
        if (!m.find()) return null;
        String value = compact(spoken.substring(m.start(1), m.end(1)));
        var extra = Set.of(more.split(" "));
        for (String w : TextNormalizer.lower(spoken.substring(0, m.start(1)) + " " + spoken.substring(m.end(1))).split("[^\\p{L}\\d]+"))
            if (!w.isEmpty() && !fill.has(w, false) && !extra.contains(w)) return null;
        return value;
    }

    private static final Pattern ENTRY = Pattern.compile("(?s)^(?:💸 |💰 )?Đã (?:ghi|sửa|cập nhật)[^#]*khoản[^#]*#(\\d{1,18}).*");

    private static final Pattern LIMIT = Pattern.compile("(?s)^(?:Đã lưu hạn mức tháng \\d+/\\d+ · |Ngân sách \\d+/\\d+ · [^\n]*\n)(.+?) (?:· Đã chi|[\\d.]+ đ).*");

    void touchedMoney(long account, String reply, String text, LocalDate today) {
        String f = ChatLanguage.fold(text);
        var limit = LIMIT.matcher(reply);
        if (limit.matches()) {
            topic(account, "B", limit.group(1));
            return;
        }
        if (reply.startsWith("📊") || f.matches(".*\\b(?:tong chi|chi bao nhieu|tieu bao nhieu|chi tiet thu chi|thu chi)\\b.*") && !ENTRY.matcher(reply).matches()) {
            topic(account, "Q", period(f, today));
            return;
        }
        var m = ENTRY.matcher(reply);
        var old = recent(account);
        if (m.matches()) remember(account, new Recent(old.reminder(), Long.valueOf(m.group(1)), old.note(), "S", time.now().getEpochSecond()), 1800);
        else if (reply.matches("(?s).*(?:nợ|trả nợ).*") && !reply.startsWith("Chưa"))
            remember(account, new Recent(old.reminder(), old.entry(), old.note(), "D", time.now().getEpochSecond()), 1800);
    }

    void touchedBatch(long uid, long account, String reply) {
        var m = Pattern.compile("(?s)^Đã ghi (\\d{1,2}) khoản.*").matcher(reply);
        if (!m.matches()) return;
        var ids = spending.latest(uid, Integer.parseInt(m.group(1))).stream().map(SpendingService.EntryView::id).toList();
        long now = time.now().getEpochSecond();
        focus.put(account, BATCH, new Batch(ids), now + 1800);
        focus.clear(account, TOPIC);
        focus.put(account, RECENT, new Recent(recent(account).reminder(), ids.size() == 1 ? ids.getFirst() : null, null, "S", now), now + 1800);
    }

    void waitForTime(long account, String content) {
        focus.put(account, WAITING, new Waiting(content), time.now().getEpochSecond() + 300);
    }

    private static final Pattern FILLER = Pattern.compile(F + "(?:^|(?<=[ ,.]))(?:ờ+m?|ừm+|à ừ|ậm ừ|kiểu như|nói chung là)[, .]+");
    private static final Pattern CORRECTED = Pattern.compile(F + "\\b\\d[\\d.,]* ?(?:nghìn|ngàn|k|triệu|tr|đồng|đ)?,? (?:à không|à nhầm|à quên|không phải|nhầm|ý (?:mình |tôi )?là)[, ]+(?=\\d[\\d.,]* ?(?:nghìn|ngàn|k|triệu|tr|đồng|đ))");

    /** Chữ nhận từ giọng nói: bỏ tiếng ngập ngừng, lấy số nói lại sau cùng, rồi dịch sang câu bot quen đọc. Nhiều khoản tiền thì mỗi khoản một dòng. */
    String heardAs(String raw, LocalDate today) {
        String s = TextNormalizer.nfc(raw).strip().replaceAll("[ \\t]+", " ").replaceFirst("[.!]+$", "");
        if (s.contains("\n") || s.contains("?") || s.startsWith("/")) return s;
        s = CORRECTED.matcher(FILLER.matcher(s).replaceAll("")).replaceAll("").strip();
        s = TAIL.matcher(HEAD.matcher(s).replaceFirst("")).replaceFirst("").strip();
        var step = reminderCreation(s, ChatLanguage.fold(s), TextNormalizer.lower(s), today);
        if (step != null && step.text() != null) return step.text();
        String money = MoneyWords.expand(s);
        if (!MoneyLike.has(ChatLanguage.fold(money))) return s;
        var parts = items(money, ChatLanguage.fold(money));
        return parts == null || parts.text() == null ? money : parts.text();
    }

    /** Câu có số tiền nhưng không phải khoản người nói vừa thu hay chi. */
    static boolean notMine(String text) {
        String low = TextNormalizer.lower(text);
        return NOT_MINE.matcher(low).matches() || NAMED_OTHER.matcher(text).matches() || MEASURE.matcher(low).matches() || DIALECT_QUESTION.matcher(low).matches();
    }

    private static final Pattern ASKING = Pattern.compile("(?U).*\\b(?:bao nhiêu|mấy|ở đâu|đâu|gì|nào|không|chưa|thế nào|ra sao|ai|xem|tìm|danh sách|tiến độ)\\b.*");
    private static final Pattern CHANGING = Pattern.compile("(?U).*\\b(?:xóa|xoá|hủy|huỷ|sửa|đổi|dời|đặt|thêm|ghi|lưu|tạo|chuyển|trả|mượn|vay|đồng ý|xác nhận|khóa|khoá|bật|tắt|nhắc|học|quên|rút|nạp|góp|mua|bán|kết thúc|bắt đầu|đăng nhập|liên kết|pin|mật khẩu|chọn|giao|gửi)\\b.*");

    /** Câu nói chỉ để hỏi, không có từ nào có thể làm đổi dữ liệu. Chỉ những câu này được trả lời thẳng từ giọng nói. */
    static boolean readOnly(String text) {
        String low = TextNormalizer.lower(TextNormalizer.nfc(text)).strip();
        return low.length() <= 120 && !low.contains("\n") && !low.startsWith("/") && !ChatLanguage.sensitive(text)
                && ASKING.matcher(low).matches() && !CHANGING.matcher(low).matches() && !MoneyLike.has(ChatLanguage.fold(MoneyWords.expand(low)));
    }

    /** Có việc nhưng chưa có giờ: gợi ý vài giờ hay dùng. */
    vn.botnhacviec.channel.OutgoingMessage askTime(UserContext ctx, String task) {
        long account = ctx.account().getId();
        waitForTime(account, task);
        var now = time.nowIn(ctx.user().zone());
        boolean late = now.getHour() >= 19;
        return ask(account, "Bạn muốn mình nhắc “" + task + "” lúc nào? Trả lời ngày giờ, ví dụ “mai 8h” hoặc “30 phút nữa”. Chưa đặt lịch.", null,
                new Option("30 phút nữa", "nhắc tôi 30 phút nữa " + task),
                late ? new Option("Sáng mai 08:00", "nhắc tôi 8h sáng mai " + task) : new Option("Tối nay 20:00", "nhắc tôi 20h hôm nay " + task),
                late ? new Option("Tối mai 20:00", "nhắc tôi 20h mai " + task) : new Option("Sáng mai 08:00", "nhắc tôi 8h sáng mai " + task));
    }

    /** Không hiểu câu này: thay vì chỉ báo lỗi, hỏi người dùng muốn làm gì với nó. */
    vn.botnhacviec.channel.OutgoingMessage unsure(long account, String text, boolean question, vn.botnhacviec.channel.OutgoingMessage plain) {
        String s = text.strip();
        if (s.length() < 3 || s.length() > 200 || s.startsWith("/") || ChatLanguage.sensitive(s) || !s.matches("(?sU).*\\p{L}{2,}.*")) return plain;
        if (question) return ask(account, "🤔 Mình không thấy bạn lưu thông tin này. Bạn muốn xem gì?", null,
                new Option("📅 Lịch sắp tới", "/list"), new Option("💰 Chi tiêu hôm nay", "tổng chi hôm nay"), new Option("📝 Ghi chú đã lưu", "/ghichu"));
        return ask(account, "🤔 Mình chưa thấy thời gian trong câu này nên chưa làm gì. Bạn muốn làm gì với “" + (s.length() > 60 ? s.substring(0, 59) + "…" : s) + "”?", null,
                new Option("⏰ Nhắc mình việc này", "nhắc tôi " + s), new Option("📝 Lưu thành ghi chú", "ghi: " + s), new Option("🔎 Tìm trong ghi chú", "/tim " + s));
    }

    /** Thêm nút chọn vào câu bot hỏi lại về tiền. */
    vn.botnhacviec.channel.OutgoingMessage choices(long uid, long account, String text, vn.botnhacviec.channel.OutgoingMessage reply) {
        if (!reply.buttons().isEmpty()) return reply;
        String spoken = MoneyWords.expand(TextNormalizer.nfc(text).strip().replaceFirst("[.!?]+$", ""));
        if (reply.text().startsWith("Đây là tiền vào hay tiền ra")) {
            var m = Pattern.compile(AMT).matcher(ChatLanguage.fold(spoken));
            if (!m.find()) return reply;
            String amount = compact(spoken.substring(m.start(1), m.end(1)));
            String who = (spoken.substring(0, m.start(1)) + " " + spoken.substring(m.end(1))).replaceAll("\\s+", " ").strip();
            String about = who.isEmpty() ? "" : " " + who;
            var options = new ArrayList<Option>(List.of(new Option("💸 Chi " + amount + about, "chi" + about + " " + amount), new Option("💰 Thu " + amount + about, "thu " + amount + about)));
            if (who.matches("(?U)(?:(?:anh|chị|em|cô|chú|bác|bạn) )?\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)?")) {
                options.add(new Option(who + " mượn mình " + amount, who + " mượn tôi " + amount));
                options.add(new Option("Mình mượn " + who + " " + amount, "tôi nợ " + who + " " + amount));
            }
            String question = reply.text();
            var recent = recent(account);
            // Vừa ghi một khoản rồi nhắn số trơn: có thể là đang sửa khoản đó
            if (who.isEmpty() && "S".equals(recent.last()) && recent.entry() != null) {
                var last = spending.latest(uid, 20).stream().filter(e -> e.id() == recent.entry()).findFirst();
                if (last.isPresent()) {
                    String fixed = money(spending.value(amount));
                    options.addFirst(new Option("✏️ Sửa “" + last.get().label() + "” thành " + fixed, "sửa khoản #" + last.get().id() + " " + spending.value(amount) + "đ"));
                    question = "Bạn muốn sửa “" + last.get().label() + "” thành " + fixed + ", hay ghi khoản mới? " + question;
                }
            }
            return ask(account, question, null, options.toArray(Option[]::new));
        }
        if (reply.text().startsWith("Số tiền chưa có đơn vị")) {
            var m = Pattern.compile("^(.+) (\\d{1,3})$").matcher(spoken);
            if (!m.matches()) return reply;
            long n = Long.parseLong(m.group(2));
            return ask(account, reply.text(), null, new Option(money(n * 1000), m.group(1) + " " + n + "k"), new Option(money(n * 1_000_000), m.group(1) + " " + n + "tr"));
        }
        return reply;
    }

    void touchedDaily(long account, String text, String reply) {
        if (reply.startsWith("📰")) topic(account, "T", "");
        if (!reply.startsWith("🌤")) return;
        String f = ChatLanguage.fold(text), place = reply.replaceFirst("(?s)^🌤 Thời tiết ([^:\n]+)[:\n].*$", "$1");
        var when = Pattern.compile("\\b(hom nay|(?:ngay )?mai|ngay kia|mot|cuoi tuan|tuan nay|(?:thu [2-7]|thu (?:hai|ba|tu|nam|sau|bay))|chu nhat)\\b").matcher(f);
        String day = when.find() ? text.length() == f.length() ? text.substring(when.start(), when.end()) : when.group() : "hôm nay";
        topic(account, "W", (f.contains(ChatLanguage.fold(place)) ? place : "") + "|" + day);
    }

    vn.botnhacviec.channel.OutgoingMessage propose(UserContext ctx, String text, ParseResult parsed) {
        return propose(ctx.user(), ctx.account().getId(), text, parsed);
    }

    vn.botnhacviec.channel.OutgoingMessage propose(AppUser user, long account, String text, ParseResult parsed) {
        String plain = "Mình chưa đặt lịch. Muốn được nhắc, bạn nhắn “nhắc tôi mai 8h họp”. Muốn lưu thông tin, bạn nhắn “ghi: …”.";
        var now = time.nowIn(user.zone());
        String task = parsed.content() == null ? "" : parsed.content().strip();
        if (!parsed.ok() || task.length() < 2 || task.length() > 100 || text.strip().endsWith("?") || TimeWords.leftover(task).isPresent()
                || TimeWords.refusal(text, now.toLocalDate()).isPresent() || SpendingService.moneyStatement(text) || ChatLanguage.sensitive(text)
                || ChatLanguage.fold(task).matches("(?:rieng|thi|la|bay gio|gio|luc|vao|co|cai|do|nay|kia|lich|hen|nhe|di|toi|den|ve|mai|ma|hom|roi|a|\\s)+")
                || TextNormalizer.lower(text).matches("(?U).*\\b(?:hôm qua|hôm kia|hom qua|đã|vừa|rồi|roi|không|khong|chưa|chua|đừng|nếu|giả sử)\\b.*"))
            return vn.botnhacviec.channel.OutgoingMessage.of(plain);
        focus.put(account, PROPOSED, new Proposed(text.replaceFirst(F + "^(?:nhắc|nhac)(?: (?:tôi|mình|tui|toi|minh))? ", ""), task, parsed.recurrence() == null ? parsed.eventAt().toString() : null), time.now().getEpochSecond() + 300);
        return vn.botnhacviec.channel.OutgoingMessage.of("Mình chưa đặt lịch. Nhắc bạn “" + task + "” "
                + (parsed.recurrence() == null ? "lúc " + VnFormat.when(parsed.eventAt(), now.toLocalDate()) : parsed.recurrence().describe())
                + (parsed.remindBefore() == null ? "" : ", nhắc trước " + VnFormat.duration((int) parsed.remindBefore().toMinutes()))
                + " nhé? Nhắn “ừ” để đặt. Nếu chỉ muốn lưu lại, nhắn “ghi: …”.");
    }

    void forget(long account) {
        for (long slot : new long[]{RECENT, WAITING, BATCH, PRICES, BUYING, PROPOSED, TOPIC, OPTIONS, FIRED}) focus.clear(account, slot);
    }

    Recent recent(long account) {
        var r = focus.get(account, RECENT, Recent.class);
        return r == null ? new Recent(null, null, null, "", 0) : r;
    }

    // ------------------------------------------------------------------ bước sớm

    Step awaitAmount(long account, String question, long entry) {
        topic(account, "X", String.valueOf(entry));
        return Step.say(question);
    }

    Step early(UserContext ctx, String raw) { return early(ctx, raw, false); }

    /** quoted: người dùng trả lời đúng một tin cũ, nên không suy ra từ việc vừa làm. */
    Step early(UserContext ctx, String raw, boolean quoted) {
        AppUser user = ctx.user();
        long account = ctx.account().getId();
        var options = focus.get(account, OPTIONS, Options.class);
        if (options != null) {
            focus.clear(account, OPTIONS);
            var step = raw.contains("\n") ? null : pick(ctx, account, options, raw);
            if (step != null) return step;
        }
        // Đồng ý xóa bằng câu có nói rõ là xóa. "ok", "ừ" trơn vẫn chưa đủ, vì xóa rồi không lấy lại được.
        if (edits.confirming(account)) {
            String said = ChatLanguage.fold(raw).replaceFirst("[.!]+$", "").strip();
            if (said.matches("(?:(?:u|uh|ok|oke|okie|vang|co|yes|dung roi|dong y|chac chan)[, ]+)?(?:xoa|huy|bo)(?: di| luon| luon di| no di| lich do| giup minh| het)+|(?:(?:u|uh|ok|oke|okie|vang|co|yes|dung roi|dong y|chac chan)[, ]+)(?:xoa|huy|bo)(?: di| luon| nhe| nha)*")) return Step.as("xác nhận xóa");
            if (said.matches("chac chan(?: roi| ma)?|dung roi|u|uh|vang")) return Step.as("ok");
            if (said.matches("(?:nham[, ]+)?(?:thoi|khong|khoan|dung)(?:[, ]+(?:xoa|huy|giu lai|giu nguyen|de do|de lai|di|da|nua))+|giu lai(?: di)?|de do(?: di)?|khoan")) return Step.as("hủy");
        }
        var notice = PlainTalkDetector.replyToPastedNotice(raw);
        if (notice.isPresent()) return Step.say(notice.get());
        // Đang chờ trả lời một bước sửa hoặc xóa: để nguyên cho bước đó.
        if (raw.startsWith("/") || raw.contains("\n") || raw.length() > 400 || edits.waiting(account)) {
            focus.clear(account, WAITING);
            focus.clear(account, PROPOSED);
            return Step.NONE;
        }
        String text = TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ");
        var sameDay = Pattern.compile(F + "\\b(?:hôm đó|ngày đó|hôm ấy|bữa đó|cùng ngày|cùng hôm|hom do|ngay do)\\b").matcher(text);
        if (!quoted && sameDay.find() && CLOCKISH.matcher(text).find() && recent(account).reminder() != null) {
            var item = reminders.any(user.getId(), recent(account).reminder());
            if (item.isPresent()) text = text.substring(0, sameDay.start()) + at(item.get(), user).format(DateTimeFormatter.ofPattern("d/M/yyyy")) + text.substring(sameDay.end());
        }
        String s = TAIL.matcher(HEAD.matcher(text.replaceFirst("[.!?]+$", "")).replaceFirst("")).replaceFirst("").strip();
        if (s.isEmpty()) return Step.NONE;
        String f = ChatLanguage.fold(s), low = TextNormalizer.lower(s);
        // Trả lời đúng một khoản cũ: bộ thu chi biết đó là khoản nào
        if (quoted && f.matches("(?:\\d+.* thoi|(?:sua |doi thanh |trong do |bao gom |con lai la ).*)")) return Step.NONE;
        boolean question = raw.strip().endsWith("?");
        if (!question && PlainTalkDetector.dependsOnWeather(s)) return Step.say(PlainTalkMessages.WEATHER_CONDITION);
        if (PlainTalkPatterns.ASK_ALLOWANCE_FOLDED.matcher(f).matches()) return Step.as("ngân sách tháng này");
        long uid = user.getId();
        var now = time.nowIn(user.zone());

        var waiting = focus.get(account, WAITING, Waiting.class);
        if (waiting != null) {
            focus.clear(account, WAITING);
            var only = parser.parse(ChatLanguage.reminder("nhắc " + s), now);
            if (!question && only.ok() && only.content().isBlank()) return Step.as("nhắc tôi " + s + " " + waiting.content());
            String said = FollowUp.onlyTime(s, now.toLocalDate());
            if (!question && said != null) return Step.as("nhắc tôi " + said + " " + waiting.content());
        }
        var proposed = focus.get(account, PROPOSED, Proposed.class);
        if (proposed != null) {
            focus.clear(account, PROPOSED);
            if (f.matches("(?:u|uh|ok|oke|okie|oki|vang|da|co|yes|duoc)(?: (?:ban|nhe|nha|dat|nhac|giup|minh|di|luon|cho|ho|voi))*|(?:nho ban|cho|nhac|dat)(?: (?:nhac|dat|giup|minh|di|luon|nhe|nha|voi|lich|dum))*|u|uh|um|ok|oke|okie|oki|co|dong y|duoc|dung|dung roi|dat di|nhac di|(?:u|uh|ok|co) (?:dat|nhac)(?: di)?|xac nhan")) return Step.as("nhắc tôi " + proposed.text());
            if (f.matches("khong|thoi|khoi|huy|khong can|thoi khoi|bo di|thoi bo di|khong dat")) return Step.say("Được, mình không đặt lịch này.");
            // Chỉ gửi giờ hoặc ngày khác: giữ phần còn lại của lịch vừa đề nghị
            String when = TimeWords.normalize(s.replaceFirst(F + "^(?:thôi )?(?:(?:đổi|sửa|dời|chuyển)(?: lại)? )?(?:thành |sang |qua |là )?", ""), now.toLocalDate());
            String said = FollowUp.onlyTime(s, now.toLocalDate());
            if (said != null) when = said;
            var only = parser.parse(ChatLanguage.reminder("nhắc " + when), now);
            if (!question && only.ok() && only.content().isBlank() && proposed.at() != null && only.recurrence() == null) {
                var old = LocalDateTime.parse(proposed.at());
                boolean dated = DATEISH.matcher(when).find(), timed = CLOCKISH.matcher(when).find() || PERIODISH.matcher(when).find();
                var clock = !timed ? old.toLocalTime() : PERIODISH.matcher(when).find() ? only.eventAt().toLocalTime() : near(only.eventAt().toLocalTime(), when, old.toLocalTime());
                var at = (dated ? only.eventAt().toLocalDate() : old.toLocalDate()).atTime(clock);
                if (!at.isAfter(now)) return Step.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đặt lịch.");
                return Step.as("nhắc tôi " + at.format(DateTimeFormatter.ofPattern("H'h'mm d/M/yyyy")) + " " + proposed.task());
            }
        }
        if (f.matches("^(?:hoc|day bot|day ban) ?:.*")) return Step.NONE;
        Step step = teaching(s, f);
        if (step == null && !quoted) step = follow.apply(ctx, account, s, f, now, question);
        if (step == null && ConversationService.notePrefix(text).isPresent()) return Step.NONE;
        if (step == null && spending.deletePending(account) && f.matches("dong y|ok|oke|okie|u|uh|xac nhan|dung roi|chot|xac nhan xoa"))
            step = Step.as("xác nhận xóa khoản");
        if (step == null && f.matches("dong y|ok|oke|okie|(?:u|uh) ?(?:luu di)?|xac nhan|luu|luu di|luu het|luu luon|chot|chot luon")) {
            var saved = spending.approveBatch(uid, account);
            if (saved.isPresent()) {
                touchedBatch(uid, account, saved.get());
                return Step.say(saved.get());
            }
        }
        if (step == null) step = bought(account, s, f);
        if (step == null) step = settings(f, low);
        if (step == null) step = reminderEdits(ctx, account, s, f, now, question);
        if (step == null) step = moneyEdits(user, account, s, f, now.toLocalDate(), question);
        if (step == null) step = reminderCreation(s, f, low, now.toLocalDate());
        // "hôm nay âm lịch ngày mấy" có chữ "hôm nay… lịch" nên phải trả lời trước phần xem lịch
        if (step == null && f.matches(".*\\bam\\b.*") && clockQuestion(f, now, user) != null) step = Step.say(clockQuestion(f, now, user));
        if (step == null) step = agenda(user, account, s, f, low, now);
        if (step == null) step = questions(user, account, s, f, low, now.toLocalDate());
        if (step == null) step = notebook(uid, s, f, low);
        if (step == null) step = money(uid, account, s, f, low, question, now.toLocalDate());
        if (step == null && !text.equals(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "))) return Step.as(text);
        return step == null ? Step.NONE : step;
    }

    private static Step teaching(String s, String f) {
        var m = Pattern.compile("^(?:tu gio|tu nay|khi)(?: ma)? (?:(?:toi|minh|t|tui) )?noi [\"“']?(.+?)[\"”']? (?:la hieu(?: la)?|nghia la|co nghia la|thi hieu(?: la)?|tuc la|la) (.+)$").matcher(f);
        if (!m.matches()) return null;
        return Step.say("Để dạy mình cách nói này, bạn gửi: “học: " + s.substring(m.start(1), m.end(1)).replaceAll("[\"“”']", "") + " = "
                + s.substring(m.start(2), m.end(2)) + "”. Mình sẽ cho xem trước rồi mới lưu. Chưa ghi gì.");
    }

    // ------------------------------------------------------------------ cài đặt

    private static String hhmm(String f) {
        var m = Pattern.compile("(\\d{1,2})(?:[:hg]| ?gio ?)?(\\d{2}|ruoi)?(?: (sang|trua|chieu|toi|dem))?").matcher(f);
        if (!m.find()) return null;
        int h = Integer.parseInt(m.group(1)), min = m.group(2) == null ? 0 : m.group(2).equals("ruoi") ? 30 : Integer.parseInt(m.group(2));
        if (m.group(3) != null && m.group(3).matches("chieu|toi|dem") && h < 12 && h > 4) h += 12;
        if (m.group(3) != null && m.group(3).equals("dem") && h == 12) h = 0;
        return h > 23 || min > 59 ? null : String.format("%02d:%02d", h, min);
    }

    private static final String TIME = "(\\d{1,2}(?:[:hg]\\d{0,2}| ?gio(?: \\d{2}| ruoi)?)?(?: (?:sang|trua|chieu|toi|dem))?)";

    private Step settings(String f, String low) {
        var quiet = Pattern.compile("^(?:dung|khong|khoi|tat)?.*(?:lam phien|yen lang|nhan (?:tin )?cho (?:minh|toi|tui)).* tu " + TIME + " (?:den|toi) " + TIME + ".*$").matcher(f);
        if (quiet.matches()) {
            String a = hhmm(quiet.group(1)), b = hhmm(quiet.group(2));
            if (a != null && b != null) return Step.as("/yenlang " + a + "-" + b);
        }
        if (f.matches("(?:tat|bo|huy|xoa)(?: che do| gio)* yen lang(?: di)?")) return Step.as("/yenlang tat");
        if (f.matches("(?:ban dem|buoi toi|dem) (?:dung|khong|khoi) (?:nhan|nhac|lam phien|gui).*"))
            return Step.say("Bạn muốn bot yên lặng từ mấy giờ tới mấy giờ? Ví dụ nhắn “/yenlang 22:00-06:00” để đặt giờ yên lặng ban đêm.");
        if (f.matches("(?:tat|dung|ngung|bo|huy|khong|dung co|thoi)(?: (?:gui|nhan))?(?: cho (?:minh|toi))? ban tin(?: nua| di| nay)*")) return Step.as("/bantin tat");
        var both = Pattern.compile("^(?:bat|dat|mo|gui)(?: cho (?:minh|toi))? ban tin (?:luc |buoi )?(?:sang )?" + TIME + "(?: sang)?(?: va| voi|,) (?:luc |buoi )?(?:toi )?" + TIME + ".*$").matcher(f);
        if (both.matches()) {
            String a = hhmm(both.group(1)), b = hhmm(both.group(2).matches(".*(?:toi|chieu|dem|sang).*") ? both.group(2) : both.group(2) + " toi");
            if (a != null && b != null) return Step.as("/bantin " + a + " " + b);
        }
        var single = Pattern.compile("^(?:bat|dat|mo|gui)(?: cho (?:minh|toi))? ban tin(?: buoi)?(?: sang)?(?: luc| vao)? " + TIME + "(?: sang)?(?: moi ngay| hang ngay)?$").matcher(f);
        if (single.matches() && hhmm(single.group(1)) != null) return Step.as("/bantin " + hhmm(single.group(1)) + " giu");
        var morning = Pattern.compile("^(?:doi |chuyen |sua )?(?:gio )?ban tin (?:buoi )?sang (?:sang |thanh |qua |luc )?" + TIME + "$").matcher(f);
        if (morning.matches() && hhmm(morning.group(1)) != null) return Step.as("/bantin " + hhmm(morning.group(1)) + " giu");
        var digest = Pattern.compile("^(?:doi |chuyen |dat )?(?:gio )?tom tat (?:buoi sang )?(?:sang |thanh |qua |luc |vao )" + TIME + "$").matcher(f);
        if (digest.matches() && hhmm(digest.group(1)) != null) return Step.as("/tomtat " + hhmm(digest.group(1)));
        if (f.matches("(?:tat|bo|dung) (?:tom tat|ban tom tat)(?: buoi sang| di)*")) return Step.as("/tomtat tat");
        var daily = Pattern.compile("^(?=.*(?:thoi tiet|tin tuc|tom tat|ban tin|viec trong ngay))(?=.*(?:moi sang|moi ngay|sang nao cung|ngay nao cung|hang ngay|buoi sang)).*?" + TIME + ".*$").matcher(f);
        if (daily.matches() && !f.matches(".*\\bnhac\\b.*")) {
            var clock = Pattern.compile("\\d{1,2}(?:[:hg]\\d{0,2}| gio(?: \\d{2}| ruoi)?)").matcher(f);
            if (clock.find() && hhmm(clock.group()) != null) return Step.as("/bantin " + hhmm(clock.group()) + " giu");
        }
        if (f.matches("(?:khoa|lock) (?:bot|chat|tai khoan)(?: cua (?:minh|toi))?(?: lai)?(?: di)?")) return Step.as("/khoa");
        if (f.matches("(?:(?:minh|toi) )?(?:muon )?(?:(?:dat|tao|doi|them|cai)(?: lai)? ma pin|(?:dat|tao|cai) pin)(?: (?:cho|bao mat|moi|bot|tai khoan).*)?")) return Step.as("/pin");
        if (f.matches("(?:cho (?:minh|toi) )?(?:xin |lay |gui )?(?:link|duong dan) (?:dang nhap|vao web|web)(?: web)?.*|(?:mo|vao|xem) (?:trang )?web(?: .*)?|dang nhap(?: web)?"))
            return Step.as("/dangnhap");
        if (f.matches("(?:xuat|tai|export|sao luu)(?: het| toan bo| tat ca)? (?:du lieu|thong tin)(?: .*)?|(?:xoa|huy)(?: het)? tai khoan(?: .*)?"))
            return Step.say((f.startsWith("xoa") || f.startsWith("huy") ? "Xóa tài khoản" : "Xuất dữ liệu")
                    + " làm trên web để có PIN bảo vệ. Nhắn /dangnhap, vào Cài đặt → Bảo mật và dữ liệu.");
        if (f.matches("(?:xem )?cai dat(?: hien tai| cua (?:minh|toi)| the nao| nhu nao| ra sao| dang)*")) return Step.as("/caidat");
        if (f.matches("(?:bot |ban )?(?:luu|giu|cat) (?:du lieu|thong tin)(?: cua (?:minh|toi))? (?:o dau|the nao|bao lau).*|du lieu (?:cua (?:minh|toi) )?(?:co an toan|luu o dau|co bi lo).*"))
            return Step.as("/privacy");
        if (f.matches("(?:cach |muon |lam sao )?(?:lien ket|ket noi)(?: tai khoan)? (?:voi )?(?:zalo|telegram)(?: .*)?")) return Step.as("/lienket");
        if (f.matches("quen (?:het |di )?(?:may |nhung )?(?:cai|thu|gi|chuyen) (?:vua |moi )?(?:noi|nay)(?: di| nay)?|quen (?:het|ngu canh)(?: di)?")) return Step.as("quên ngữ cảnh");
        if (f.matches("(?:ban|bot|may) (?:da )?hoc (?:duoc )?(?:nhung )?gi(?: roi)?|(?:xem )?(?:cac )?mau (?:da|cau) (?:hoc|day)")) return Step.as("/dahoc");
        return null;
    }

    // ------------------------------------------------------------------ sửa lịch

    private static final Pattern DATEISH = Pattern.compile(F + "\\b(?:mai|mốt|kia|nay|thứ|t[2-7]|chủ nhật|cn|tuần|tháng|ngày|rằm|\\d{1,2}/\\d{1,2})\\b");
    private static final Pattern CLOCKISH = Pattern.compile("\\d{1,2}(?:[:hg]| ?giờ| ?gio| rưỡi| ruoi)");
    private static final Pattern PERIODISH = Pattern.compile(F + "\\b(?:sáng|trưa|chiều|tối|đêm|sang|trua|chieu)\\b");

    private static String noun(String part) {
        return part == null ? "" : part.replaceAll("\\b(?:cai|lich|nhac|bao thuc|hen|cuoc|buoi|viec|do|nay|kia|ay|vua roi|vua dat|hoi nay|luc nay|ngay|sang|chieu|toi|mai|hom nay|di|cua minh|cua toi|gio|giup|minh|cho|no|lai|thoi|a|u|uh|len|xuong)\\b", " ")
                .replaceAll("\\s+", " ").strip();
    }

    private sealed interface Target {}
    private record Found(Reminder item) implements Target {}
    private record Ask(String text) implements Target {}

    /** Lịch mà người dùng đang nói tới, null nếu câu này không nói về lịch nào của họ. */
    private Target target(AppUser user, Recent recent, String part, boolean mentionsReminder) {
        var items = reminders.upcoming(user.getId());
        var ordinal = Pattern.compile("\\b(?:cai|so|lich|muc)(?: so| thu)? (dau tien|dau|cuoi|\\d{1,2}|nhat|hai|ba)\\b").matcher(part == null ? "" : part);
        if (ordinal.find() && !items.isEmpty()) {
            int i = switch (ordinal.group(1)) { case "dau tien", "dau", "nhat" -> 1; case "hai" -> 2; case "ba" -> 3; case "cuoi" -> items.size(); default -> Integer.parseInt(ordinal.group(1)); };
            return i >= 1 && i <= items.size() ? new Found(items.get(i - 1)) : new Ask("Không có lịch số " + i + ". Xem lại bằng /list. Chưa đổi gì.");
        }
        String key = noun(part);
        if (!key.isEmpty()) {
            var hits = items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (hits.size() == 1) return new Found(hits.getFirst());
            if (hits.size() > 1) return new Ask("Có " + hits.size() + " lịch giống “" + key + "”:\n" + list(hits, user) + "\nBạn nói rõ thêm nhé, hoặc dùng số trong /list. Chưa đổi gì.");
            return null;
        }
        if (recent.reminder() != null && ("R".equals(recent.last()) || mentionsReminder)) {
            var hit = items.stream().filter(r -> r.getId().equals(recent.reminder())).findFirst();
            if (hit.isPresent()) return new Found(hit.get());
        }
        if (!mentionsReminder || items.isEmpty()) return null;
        return items.size() == 1 ? new Found(items.getFirst()) : new Ask("Bạn muốn đổi lịch nào?\n" + list(items, user) + "\nVí dụ “dời cái số 1 sang 9h”. Chưa đổi gì.");
    }

    private String list(List<Reminder> items, AppUser user) {
        var today = time.nowIn(user.zone()).toLocalDate();
        var all = reminders.upcoming(user.getId()).stream().map(Reminder::getId).toList();
        return String.join("\n", items.stream().limit(8).map(r -> (all.indexOf(r.getId()) + 1) + ". " + VnFormat.when(at(r, user), today) + " — " + r.getContent()).toList());
    }

    static LocalDateTime at(Reminder r, AppUser user) { return LocalDateTime.ofInstant(r.getEventAt(), user.zone()); }

    Step changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content) {
        var now = time.nowIn(user.zone());
        if (at != null && !at.isAfter(now)) return Step.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.");
        var updated = reminders.change(user, r.getId(), at, rule, setRule, before, content);
        if (updated.isEmpty()) return Step.say("Lịch này không còn chờ nhắc. Xem lại bằng /list.");
        var x = updated.get();
        edits.reminder(account, x.getId());
        touchedReminder(account, x.getId());
        return Step.say("✏️ Đã sửa lịch " + x.getContent() + "\n⏰ " + VnFormat.when(at(x, user), now.toLocalDate())
                + (x.recurrenceRule() == null ? "" : "\n🔁 Lặp lại " + x.recurrenceRule().describe())
                + (x.getRemindBeforeMinutes() == null ? "" : "\n🔔 Nhắc trước " + VnFormat.duration(x.getRemindBeforeMinutes()))
                + plans.conflict(user, at(x, user), x.getId()));
    }

    private static int minutes(String amount, String unit) {
        if (amount.startsWith("nua")) return unit != null && unit.startsWith("ngay") ? 720 : 30;
        int n = amount.equals("mot") ? 1 : Integer.parseInt(amount.replaceAll("\\D", ""));
        return unit.startsWith("p") ? n : unit.startsWith("ngay") ? n * 1440 : n * 60;
    }

    private static final Pattern SHIFT = Pattern.compile("^(?:(.*?) ?)??\\b(doi|lui|day|hoan|don|nhich|keo|tang)?(?: (?:no|cai do|lich do|gio))?(?: (?:lai|len|xuong|ra|them))*(?: (som|tre|muon))?(?: (?:lai|len|hon|them))* (nua|mot|\\d{1,3}) ?(tieng|gio|h|phut|p|ph)(?: (ruoi))?(?: nua| di)*$");
    private static final Pattern MOVE = Pattern.compile("^(?:(.*?) )??(doi|chuyen|lui|hoan|day|cho|sua|don)\\b(?: (?:lich|gio|lai))?(.*?) (sang|qua|thanh|toi|den|lai|ve|vao) (.+)$");
    private static final Pattern BEFORE = Pattern.compile("^(?:nho )?(?:nhac|bao)(?: (?:minh|toi|tui))? (?:truoc|som hon|som)(?: truoc)? (nua|mot|\\d{1,3}) ?(tieng|gio|phut|p|ngay)$");
    private static final Pattern RENAME = Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de)(?: (?:lich|cai) (?:do|nay))? (?:thanh|sang|la) (.+)$");

    private Step reminderEdits(UserContext ctx, long account, String s, String f, LocalDateTime now, boolean question) {
        if (question || f.matches(".*\\b(?:ban tin|tom tat|yen lang|ngan sach|han muc|vi|ghi chu)\\b.*|.*\\b(?:duoc khong|co nen|hay khong)$")) return null;
        AppUser user = ctx.user();
        var recent = recent(account);
        boolean mentions = f.matches(".*\\b(?:lich|nhac|bao thuc|hen)\\b.*");
        if (recent.reminder() == null && !mentions && !f.matches(".*\\b(?:doi|chuyen|lui|hoan|day|huy|xoa)\\b.*")) return null;

        // Đổi nội dung
        var m = RENAME.matcher(f);
        if (m.matches() && "R".equals(recent.last()) && target(user, recent, "", true) instanceof Found hit)
            return changed(user, account, hit.item(), null, null, false, null, s.substring(m.start(1)));
        // Nhắc trước
        m = BEFORE.matcher(f);
        if (m.matches() && target(user, recent, "", "R".equals(recent.last())) instanceof Found hit)
            return changed(user, account, hit.item(), null, null, false, minutes(m.group(1), m.group(2)), null);
        // Lặp lại
        m = Pattern.compile("^(?:cho no |cho |lich do |cai do )?lap(?: lai)? (?:hang|moi) (ngay|tuan|thang)$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var at = at(hit.item(), user);
            var rule = switch (m.group(1)) {
                case "ngay" -> Recurrence.daily(at.toLocalTime());
                case "tuan" -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                default -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
            };
            return changed(user, account, hit.item(), at, rule, true, null, null);
        }
        m = Pattern.compile("^(?:chi nhac|nhac) (?:vao )?((?:tu )?(?:thu|t[2-7]|chu nhat|cn|ngay trong tuan|cac ngay).*?)(?: thoi)$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var parsed = parser.parse("nhắc " + s.substring(m.start(1), m.end(1)) + " hàng tuần", now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), at(hit.item(), user).toLocalTime());
                return changed(user, account, hit.item(), rule.nextAfter(now), rule, true, null, null);
            }
        }
        // "lặp lại từ thứ 2 tới thứ 6"
        m = Pattern.compile("^(?:cho no |cho |lich do |cai do )?lap(?: lai)?(?: vao)? ((?:tu )?(?:thu|t[2-7]|chu nhat|cn|cac ngay|ngay thuong|ngay lam viec|cuoi tuan)\\b.*?)(?: (?:hang|moi) tuan)?$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var parsed = parser.parse("nhắc " + s.substring(m.start(1), m.end(1)) + " hàng tuần", now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY && parsed.content().isBlank()) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), at(hit.item(), user).toLocalTime());
                return changed(user, account, hit.item(), rule.nextAfter(now), rule, true, null, null);
            }
        }
        // "riêng thứ 6 thì 6 giờ": tách thứ đó ra giờ khác, các thứ còn lại giữ nguyên
        m = Pattern.compile("^(?:rieng|con|chi rieng) (?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|t([2-7])|(chu nhat|cn))(?: (?:hang tuan|moi tuan))?(?: thi)?(?: (?:la|doi (?:thanh|sang|qua)|nhac|luc|vao))* (.+)$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit && hit.item().isRecurring()) {
            var rule = hit.item().recurrenceRule();
            var day = DayOfWeek.of(m.group(3) != null ? 7 : weekday(m.group(1) != null ? m.group(1) : m.group(2)));
            String when = TimeWords.normalize(s.substring(m.start(4)), now.toLocalDate());
            var parsed = parser.parse("nhắc " + when, now.toLocalDate().atStartOfDay());
            if (CLOCKISH.matcher(when).find() && parsed.ok() && parsed.recurrence() == null && parsed.content().isBlank()) {
                var clock = PERIODISH.matcher(when).find() ? parsed.eventAt().toLocalTime() : near(parsed.eventAt().toLocalTime(), when, rule.time());
                return split(ctx, hit.item(), day, clock);
            }
        }
        // Bỏ một lần của lịch lặp
        if (f.matches("(?:mai|ngay mai|hom nay|bua nay|lan toi|lan nay)(?: thi)?(?: cho)? (?:nghi|khoi|bo qua|bo|khong can)(?: (?:nhac|mot|1|bua|buoi|hom|lan|di))*")
                && target(user, recent, "", true) instanceof Found hit && hit.item().isRecurring()
                && (f.startsWith("lan ") || at(hit.item(), user).toLocalDate().equals(f.matches("(?:ngay )?mai\\b.*") ? now.toLocalDate().plusDays(1) : now.toLocalDate()))) {
            var next = hit.item().recurrenceRule().nextAfter(at(hit.item(), user));
            return changed(user, account, hit.item(), next, null, false, null, null);
        }
        // Dời cả nhóm
        if (f.matches(".*\\b(?:doi|chuyen|lui|hoan|huy|xoa)\\b.*\\b(?:ca hai|ca 2|tat ca|het|ca ba|toan bo)\\b.*") && (mentions || "R".equals(recent.last())) && !f.matches(".*\\b(?:khoan|chi|tieu|no)\\b.*"))
            return Step.say("Mình đổi từng lịch một để tránh nhầm. Bạn nói tên lịch, ví dụ “dời họp sang thứ 6”. Chưa đổi gì.");
        // Lùi, đẩy theo khoảng thời gian
        m = SHIFT.matcher(f);
        if (m.matches() && (m.group(2) != null || m.group(3) != null) && !f.matches(".*\\b(?:sang|qua|thanh|toi|truoc)\\b.*")
                && target(user, recent, m.group(1), mentions) instanceof Target found) {
            if (found instanceof Ask ask) return Step.say(ask.text());
            var item = ((Found) found).item();
            int delta = minutes(m.group(4), m.group(5)) + (m.group(6) != null ? 30 : 0);
            if ("som".equals(m.group(3))) delta = -delta;
            var at = at(item, user).plusMinutes(delta);
            return changed(user, account, item, at, item.isRecurring() ? item.recurrenceRule().changeTime(at(item, user).toLocalTime(), at.toLocalTime()) : null, item.isRecurring(), null, null);
        }
        // "à không phải mai mà là mốt"
        m = Pattern.compile("^(?:a |u |o )?khong phai (.+?) ma (?:la )?(.+)$").matcher(f);
        if (m.matches() && "R".equals(recent.last())) {
            var step = move(user, account, recent, "", s.substring(m.start(2)), now, true);
            if (step != null) return step;
        }
        m = MOVE.matcher(f);
        if (m.matches()) {
            String before = m.group(1) == null ? "" : m.group(1), middle = m.group(3) == null ? "" : m.group(3);
            // "sửa lại 8 rưỡi": từ nối chính là "lại"
            var step = move(user, account, recent, (before + " " + middle).strip(), s.substring(m.start(5)), now, mentions);
            if (step != null) return step;
        }
        if ("R".equals(recent.last()) && s.length() < 40 && time.now().getEpochSecond() - recent.at() <= 120) {
            var step = move(user, account, recent, "", s.replaceFirst(F + "^(?:à|ừ|thôi|nhầm|sửa lại|là)[, ]+", ""), now, true);
            if (step != null) return step;
        }
        // Vừa đặt lịch xong mà nhắn "hủy": hỏi lại đúng lịch đó
        if (f.matches("(?:thoi )?huy(?: di)?") && "R".equals(recent.last()) && time.now().getEpochSecond() - recent.at() <= 120) f = "huy lich nay";
        // Hủy
        if (f.matches("^(?:thoi |a |u )?(?:huy|xoa|bo|dung|ngung|khoi|tat|dep|khong can|khoi can)\\b.*") && !f.matches(".*\\b(?:khoan|chi|tieu|no|chuyen di|hoa don|nhac nho gi)\\b.*")) {
            String part = f.replaceFirst("^(?:thoi |a |u )?(?:huy|xoa|bo|dung|ngung|khoi|tat|dep|khong can|khoi can)(?: bo)? ?", "").replaceAll("\\b(?:nua|di|nhe)$", "");
            boolean bare = noun(part).isEmpty();
            boolean about = mentions || f.equals("huy lich nay");
            if (about || !bare || part.matches(".*\\bcai\\b.*") && "R".equals(recent.last())) {
                var found = target(user, recent, part, about);
                if (found instanceof Ask ask) return Step.say(ask.text());
                if (found instanceof Found hit) {
                    var prompt = edits.selectItem(user, account, true, hit.item().getId(), true);
                    return new Step(null, new vn.botnhacviec.channel.OutgoingMessage("“" + hit.item().getContent() + "” lúc " + VnFormat.time(at(hit.item(), user).toLocalTime()) + ". " + prompt.text(), prompt.buttons()));
                }
            }
        }
        return null;
    }

    /** Một thứ trong tuần sang giờ riêng, các thứ còn lại giữ nguyên. */
    Step split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock) {
        var rule = item.recurrenceRule();
        String content = item.getContent();
        var split = reminders.splitDay(ctx, item.getId(), day, clock);
        if (split.isEmpty()) return Step.say("Lịch “" + content + "” không lặp vào " + Recurrence.dayName(day) + " cùng các thứ khác nên chưa đổi gì. Xem lại bằng /list.");
        if (split.get() instanceof ReminderService.CreateOutcome.LimitReached limit) return Step.say(limit.reason() + " Chưa đổi gì.");
        var rest = new TreeSet<>(rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : rule.days());
        rest.remove(day);
        return Step.say("✏️ Đã đổi riêng " + Recurrence.dayName(day) + " của “" + content + "” sang " + VnFormat.time(clock)
                + ".\nCác ngày " + String.join(", ", rest.stream().map(Recurrence::dayName).toList()) + " vẫn " + VnFormat.time(rule.time()) + ".");
    }

    static int weekday(String word) {
        return word.matches("\\d") ? Integer.parseInt(word) - 1 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(word) + 1;
    }

    /** "đổi thành 5h30" của lịch 6h sáng là 5h30 sáng: chọn nửa ngày gần giờ cũ nhất. */
    static LocalTime near(LocalTime chosen, String phrase, LocalTime old) {
        var hour = Pattern.compile(F + "(?<!\\d)(\\d{1,2})(?:[:hg]| ?giờ| ?gio| rưỡi| ruoi)").matcher(phrase);
        if (!hour.find()) return chosen;
        int h = Integer.parseInt(hour.group(1));
        var other = chosen.plusHours(12);
        return h >= 1 && h <= 12 && Math.abs(Duration.between(old, other).toMinutes()) < Math.abs(Duration.between(old, chosen).toMinutes()) ? other : chosen;
    }

    /** Dời lịch theo cụm chỉ thời gian. Null nếu cụm đó không phải thời gian. */
    private Step move(AppUser user, long account, Recent recent, String part, String when, LocalDateTime now, boolean mentions) {
        String phrase = TimeWords.normalize(when.replaceAll(F + "[, ]*\\b(?:cùng giờ|cung gio|giờ cũ|như cũ)\\b", ""), now.toLocalDate()).strip();
        if (phrase.isEmpty() || phrase.matches(".*\\d ?(?:k|đ|tr|triệu|nghìn)\\b.*")) return null;
        boolean nextWeek = ChatLanguage.fold(phrase).matches("tuan (?:sau|toi)");
        boolean dated = DATEISH.matcher(phrase).find(), clock = CLOCKISH.matcher(phrase).find(), period = PERIODISH.matcher(phrase).find();
        if (!dated && !clock && !period) return null;
        var parsed = parser.parse("nhắc " + phrase, now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        var found = target(user, recent, part, mentions);
        if (found == null) return null;
        if (found instanceof Ask ask) return Step.say(ask.text());
        return moveTo(user, account, ((Found) found).item(), phrase, now);
    }

    /** Dời đúng lịch này theo cụm chỉ thời gian: chỉ nói giờ thì giữ ngày, chỉ nói ngày thì giữ giờ. */
    Step moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now) {
        String phrase = words.replaceAll(F + "\\b(?:đầu|dau) (?:tuần|tuan) (?:sau|tới|toi)\\b", "thứ 2 tuần sau");
        if (phrase.equals(TextNormalizer.fold(phrase))) phrase = phrase.replaceAll("\\bthu (?=[2-7hbtns])", "thứ ").replaceAll("\\bchu nhat\\b", "chủ nhật").replaceAll("\\bngay\\b", "ngày").replaceAll("\\bhom\\b", "hôm").replaceAll("\\bgio\\b", "giờ")
                .replaceAll("\\bruoi\\b", "rưỡi").replaceAll("\\btuan\\b", "tuần").replaceAll("\\bcuoi\\b", "cuối").replaceAll("\\btoi\\b", "tối").replaceAll("\\bchieu\\b", "chiều").replaceAll("\\bsang\\b", "sáng").replaceAll("\\btrua\\b", "trưa").replaceAll("\\bthang\\b", "tháng");
        boolean nextWeek = ChatLanguage.fold(phrase).matches("tuan (?:sau|toi)");
        boolean dated = DATEISH.matcher(phrase).find(), clock = CLOCKISH.matcher(phrase).find() || phrase.matches(F + ".*\\d ?(?:gio|ruoi)\\b.*"), period = PERIODISH.matcher(phrase).find();
        var parsed = parser.parse("nhắc " + (nextWeek ? "ngày mai" : phrase), now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        if (!parsed.ok()) return Step.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.");
        var old = at(item, user);
        if (parsed.recurrence() != null) {
            var rule = parsed.timeDefaulted() ? parsed.recurrence().changeTime(parsed.eventAt().toLocalTime(), old.toLocalTime()) : parsed.recurrence();
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        LocalDate date = nextWeek ? old.toLocalDate().plusWeeks(1) : dated ? parsed.eventAt().toLocalDate() : old.toLocalDate();
        LocalTime clockTime = clock || period ? parsed.eventAt().toLocalTime() : old.toLocalTime();
        if (clock && !period) clockTime = near(clockTime, phrase, old.toLocalTime());
        if (item.isRecurring()) {
            if (dated) return Step.say("Đây là lịch lặp lại. Để đổi riêng một lần, nhắn “riêng mai 9h”. Để đổi cả chuỗi, chỉ gửi giờ mới. Chưa đổi gì.");
            var rule = item.recurrenceRule().changeTime(old.toLocalTime(), clockTime);
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        return changed(user, account, item, date.atTime(clockTime), null, false, null, null);
    }

    // ------------------------------------------------------------------ đặt lịch

    private static final Pattern WAKE = Pattern.compile("^(.*?)\\b(?:danh thuc|goi|keu)(?: (?:minh|toi|tui|t|em|anh))? (day)?\\b ?(.*)$");

    private Step reminderCreation(String s, String f, String low, LocalDate today) {
        boolean timed = f.matches(".*(?:\\d|\\b(?:mai|mot|hom nay|toi nay|chieu nay|thu|chu nhat|gio|tieng|phut)\\b).*");
        if (!timed || f.matches(".*\\b(?:may gio|luc nao|khi nao|bao gio)\\b.*") || low.matches("(?U).*\\b(?:không|chưa|đừng|khỏi)\\b.*")) return null;
        String out = null;
        s = s.replaceFirst(F + "^(?:(?:xin vui lòng|vui lòng|làm ơn|hãy|xin) )+", "");
        f = ChatLanguage.fold(s);
        var m = Pattern.compile(F + "^(?:(?:mình|tôi) (?:cần|muốn) )?(?:cài đặt |đặt |cài |hẹn |tạo |để |bật )?(?:giúp |cho )?(?:mình |tôi )?(?:một |1 )?(?:cái )?báo thức(?: cho)?(?: mình| tôi)?(?: lúc| vào)? (.+)$").matcher(s);
        if (m.matches()) out = "nhắc tôi " + m.group(1) + (m.group(1).matches(F + ".*\\b(?:để|đi|làm)\\b.*") ? "" : " báo thức");
        m = Pattern.compile(F + "^(?:đặt |cài )?hẹn giờ (\\d{1,3}) ?(phút|p|tiếng|giờ)(.*)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1) + " " + m.group(2) + " nữa" + (m.group(3).isBlank() ? " hết giờ" : m.group(3));
        m = Pattern.compile(F + "^(?:đặt|tạo|thêm|lên)(?: giúp| cho| hộ)?(?: mình| tôi)?(?: một| cái| 1)? (?:lịch trình|lịch hẹn|cuộc hẹn|lịch)(?: mới)?(?: cho| vào| để| về)? (.+)$").matcher(s);
        if (out == null && m.matches() && !f.matches("^(?:dat|tao) lich \\d.*")) out = "nhắc tôi " + m.group(1);
        m = Pattern.compile(F + "^(?:đặt|tạo|thêm|lên lịch|lên)(?: cho mình| cho tôi| giúp mình)?(?: một| 1)? ((?:cuộc họp|cuộc gặp|buổi họp|buổi hẹn|cuộc gọi|sự kiện) .+)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1);
        m = Pattern.compile(F + "^thêm (?:một )?(.+?) vào lịch(?: của (?:mình|tôi))?(?: (.+))?$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1) + (m.group(2) == null ? "" : " " + m.group(2));
        m = Pattern.compile(F + "^(?:mình|tôi) (?:cần|muốn|phải) (?:thức )?dậy (?:lúc |vào )?(.+)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1) + " dậy";
        m = Pattern.compile(F + "^(?:đặt|tạo|thêm|cài)(?: cho mình| cho tôi| giúp mình)?(?: một| cái)? (?:lời )?(?:nhắc nhở|nhắc)(?: mới)?(?: cho| vào| rằng| để| về)? (.+)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1).replaceFirst(F + "\\brằng (?:tôi|mình) (?:có )?", "");
        var wake = WAKE.matcher(f);
        if (out == null && !f.contains("nhac") && wake.matches() && low.matches("(?U).*\\b(?:đánh thức|gọi|kêu)\\b.*") && (wake.group(2) != null || low.contains("đánh thức")
                || low.matches("(?U).*\\b(?:gọi|kêu) (?:mình|tôi|tui|t|em|anh) .*"))) {
            String task = wake.group(3).isBlank() || wake.group(2) == null && low.contains("đánh thức") ? "dậy " : wake.group(2) == null ? "" : "dậy ";
            String lead = s.substring(0, wake.end(1)).strip();
            String rest = s.substring(wake.start(3)).strip();
            lead = lead.replaceFirst(F + "\\bnhớ$", "").replaceFirst(F + "^(?:tôi |mình )?(?:cần|muốn|nhờ|làm ơn)(?: bạn| bot)?$", "").strip();
            out = "nhắc tôi " + (lead + " " + (task.isBlank() ? rest : rest.matches(F + "^(?:lúc|vào|\\d|mai|sáng).*") ? rest + " dậy" : task + rest)).strip();
        }
        String check = out == null ? s : out;
        if (!ChatLanguage.fold(check).matches(".*\\b(?:nhac|dat lich|hen gio)\\b.*")) return null;
        var refusal = TimeWords.refusal(check, today);
        if (refusal.isPresent()) return Step.say(refusal.get());
        // "8h tối nay xem bóng đá nhắc trước 15 phút", "... nhắc mình nhé": lời nhắc nằm ở cuối câu
        if (out == null && f.matches("^(?!nhac|nho|dat|hen|bot).*\\bnhac(?: (?:minh|toi|tui))?(?: truoc \\d.*)?$")) out = "nhắc tôi "
                + s.replaceFirst(F + "[, ]*\\b(?:nhớ )?nhắc(?: mình| tôi| tui)?$", "").replaceFirst(F + "[, ]*\\bnhắc (?:mình |tôi )?(?=trước \\d)", " ");
        return out == null ? null : Step.as(out);
    }

    // ------------------------------------------------------------------ xem lịch, giờ trống

    Step showAgenda(AppUser user, long account, LocalDate from, LocalDate to, String part, LocalDate today) {
        topic(account, "A", from.toString());
        return Step.say(agendaText(user, from, to, part, today));
    }

    private Step agenda(AppUser user, long account, String s, String f, String low, LocalDateTime now) {
        if (f.matches(".*\\b(?:tieu|chi|xai|an|uong|mua|no|thu nhap|thu chi|tong thu|luong|hot|co gi moi|thoi tiet|sinh nhat|hoa don|du an|ghi chu|tin|nhac (?:minh|toi|tui))\\b.*")) return null;
        // Dạng ngắn này đã có danh sách kèm nút sửa, xóa từng lịch
        if (f.matches("(?:hom nay|mai|ngay mai|ngay kia)(?: (?:toi|minh|tui))? co (?:(?:viec|lich) )?gi")) return null;
        LocalDate today = now.toLocalDate(), from = null, to = null;
        var wd = Pattern.compile("\\b(?:thu ([2-7])|thu (hai|ba|tu|nam|sau|bay)|t([2-7])|(chu nhat|cn))\\b").matcher(f);
        if (wd.find()) {
            int d = wd.group(1) != null ? Integer.parseInt(wd.group(1)) - 1 : wd.group(3) != null ? Integer.parseInt(wd.group(3)) - 1
                    : wd.group(4) != null ? 7 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(wd.group(2)) + 1;
            from = to = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        } else if (f.matches(".*\\btuan nay\\b.*")) { from = today; to = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (f.matches(".*\\btuan (?:sau|toi)\\b.*")) { from = today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)); to = from.plusDays(6); }
        else if (f.matches(".*\\b(?:ngay kia|mot|ngay mot)\\b.*") && low.matches("(?U).*\\b(?:ngày kia|mốt|ngay kia)\\b.*")) from = to = today.plusDays(2);
        else if (f.matches(".*\\bmai\\b.*")) from = to = today.plusDays(1);
        else if (f.matches(".*\\b(?:hom nay|toi nay|chieu nay|sang nay|trua nay|nay|bua ni)\\b.*")) from = to = today;
        else if (onDate(s, today) != null) from = to = onDate(s, today);
        else if (f.matches(".*\\bthang nay\\b.*")) { from = today; to = YearMonth.from(today).atEndOfMonth(); }
        else if (f.matches(".*\\bthang (?:sau|toi)\\b.*")) { from = YearMonth.from(today).plusMonths(1).atDay(1); to = YearMonth.from(from).atEndOfMonth(); }
        else if (f.matches(".*\\bsap toi\\b.*")) { from = today; to = today.plusDays(30); }
        String part = f.matches(".*\\bsang\\b.*") ? "sang" : f.matches(".*\\btrua\\b.*") ? "trua" : f.matches(".*\\bchieu\\b.*") ? "chieu"
                : low.matches("(?U).*\\b(?:tối|đêm)\\b.*") ? "toi" : "";
        boolean free = f.matches(".*\\b(?:ranh|trong|slot|khoang trong)\\b.*") && f.matches(".*\\b(?:luc nao|khi nao|may gio|gio nao|slot|kiem|tim|cho trong|gio trong)\\b.*");
        if (free && from != null && from.equals(to)) return Step.say(plans.freeTimes(user, from, part));
        var arrange = Pattern.compile("^(hom nay|mai|ngay mai|ngay kia) (?:xep|sap xep)(?: giup| cho)?(?: minh| toi)?(?: buoi| lich| gio)? (.+)$").matcher(f);
        if (arrange.matches()) return Step.as("xếp lịch " + s.substring(0, arrange.end(1)) + " " + s.substring(arrange.start(2)));
        boolean ask = f.matches(".*\\b(?:co (?:nhung )?(?:lich|hen|viec|gi|cuoc hop|cuoc hen|su kien|bao thuc|loi nhac)|(?:cuoc hop|cuoc hen|su kien|bao thuc|loi nhac) (?:nao|gi)|ban gi|ban khong|co ban|ranh khong|nhung lich nao|lich gi|viec gi|nhung gi|lam gi|may lich|co ranh|co gi|gi khong|lich nao|cuoc hen nao)\\b.*")
                || f.matches(".*\\b(?:gi|nao|khong)$") && f.matches(".*\\b(?:lich|hen|ban|ranh|viec)\\b.*");
        if (f.matches("(?:con |co |dang co )?may (?:cai )?(?:lich|loi nhac|nhac)(?: .*)?|(?:con )?(?:nhung )?lich nao(?: chua nhac| sap toi)?")
                || from == null && f.matches("(?:cho (?:minh |toi )?)?(?:xem |biet |hien thi |mo |kiem tra )?(?:cac |tat ca |nhung |danh sach )?(?:lich trinh|lich|bao thuc|loi nhac|su kien|cuoc hen|cuoc hop)(?: cua (?:minh|toi)| sap toi| da dat| hien tai| hien co| (?:nao|gi))*(?: khong)?")
                || from == null && f.matches("(?:minh |toi )?(?:co|dang co|con|da dat) (?:nhung |bao nhieu |cac |may )?(?:bao thuc|loi nhac|cuoc hen|cuoc hop|su kien|lich hen)(?: nao| gi| sap toi| da dat| khong)*")) return Step.as("/list");
        if (ask && from != null && !f.matches(".*\\b(?:luu|ghi|nho|hop voi ai)\\b.*")) return showAgenda(user, account, from, to, part, today);
        // "cái họp là lúc mấy giờ ấy nhỉ"
        var when = Pattern.compile("^(?:cai |lich |cuoc |buoi )?(.+?) (?:la |vao )?(?:luc )?(?:may gio|luc nao|khi nao|hom nao|ngay nao)(?: ay| the)?$").matcher(f);
        if (when.matches()) {
            String key = noun(when.group(1));
            var hits = reminders.upcoming(user.getId()).stream().filter(r -> !key.isEmpty() && (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (!hits.isEmpty()) return Step.say("📅 " + String.join("\n", hits.stream().limit(5).map(r -> r.getContent() + " · " + VnFormat.when(at(r, user), today)).toList()));
        }
        // "cho mình xem các báo thức đã đặt", "lời nhắc tiếp theo là gì", "cuộc họp với Nam mấy giờ"
        if (!f.matches(".*\\b" + ITEM + "\\b.*") || !f.matches(".*\\b(?:xem|hien thi|liet ke|cho (?:toi|minh) biet|dua cho|kiem tra|nhung|cac|tat ca|nao|gi|khi nao|may gio|bao nhieu|tiep theo|ke tiep|sap toi|sap den|chua|khong)\\b.*")
                || f.matches("^(?:(?:hay|lam on|giup|ban|vui long|minh|toi|muon) )*(?:dat|tao|them|cai|huy|xoa|doi|chuyen|sua|bat|tat|len|nhac|ghi|luu)\\b.*") && !f.matches(".*\\b(?:may gio|nao|khi nao|luc nao)\\b.*")
                || f.matches(".*\\b(?:am lich|duong lich|lich su|lich chieu|lich thi dau|lich nghi|du lich)\\b.*")) return null;
        String rest = f.replaceAll("\\b" + ITEM + "\\b", " ").replaceAll("\\b(?:cho|minh|toi|tui|em|biet|xem|hien thi|hien tai|hien|liet ke|danh sach|dua|kiem tra|mo|nhung|cac|tat ca|bat ky|nao|gi|la|khi|luc|may|gio|bao nhieu|bao|nhieu|tiep theo|ke tiep|sap|toi|den|toi day|da|duoc|dang|dat|cai|len|co|con|cua|chua|khong|vui long|lam on|hay|ban|the|trong|vao|ngay|thang|tuan|nay|sau|mai|hom|kia|mot|sang|trua|chieu|dem|thu|hai|ba|tu|nam|bay|chu nhat|cn|t[2-7]|\\d+|/|thi|o|ve|va|reo|keu|bat dau|dien ra|thoi gian|a|nhi|a nhi|roi|xay ra)\\b", " ")
                .replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) return from == null ? Step.as("/list") : showAgenda(user, account, from, to, part, today);
        var hits = reminders.upcoming(user.getId()).stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + rest + " ")).toList();
        return hits.isEmpty() ? null : Step.say("📅 " + String.join("\n", hits.stream().limit(5).map(r -> r.getContent() + " · " + VnFormat.when(at(r, user), today)).toList()));
    }

    private static final String ITEM = "(?:bao thuc|chuong bao|loi nhac|nhac nho|cuoc hen|lich hen|cuoc hop|buoi hop|su kien|lich trinh|ke hoach|viec phai lam|viec can lam|lich)";

    /** "ngày 20", "ngày hai mươi tháng sáu", "20/12": lần tới của ngày đó. Null nếu câu không nêu ngày. */
    static LocalDate onDate(String s, LocalDate today) {
        var m = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b|\\bngay (\\d{1,2})(?: thang (\\d{1,2}))?(?: nam (\\d{4}))?\\b").matcher(ChatLanguage.fold(TimeWords.normalize(s, today)));
        if (!m.find()) return null;
        int d = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(4));
        String month = m.group(1) != null ? m.group(2) : m.group(5), year = m.group(1) != null ? m.group(3) : m.group(6);
        try {
            if (month == null) {
                for (var ym = YearMonth.from(today); ; ym = ym.plusMonths(1)) if (d <= ym.lengthOfMonth() && !ym.atDay(d).isBefore(today)) return ym.atDay(d);
            }
            if (year != null) return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), d);
            var day = LocalDate.of(today.getYear(), Integer.parseInt(month), d);
            return day.isBefore(today) ? day.plusYears(1) : day;
        } catch (DateTimeException e) { return null; }
    }

    private String agendaText(AppUser user, LocalDate from, LocalDate to, String part, LocalDate today) {
        int a = switch (part) { case "trua" -> 11; case "chieu" -> 12; case "toi" -> 18; default -> 0; };
        int b = switch (part) { case "sang" -> 12; case "trua" -> 14; case "chieu" -> 18; default -> 24; };
        var lines = new TreeMap<LocalDateTime, String>();
        for (var r : reminders.upcoming(user.getId())) {
            var at = at(r, user);
            var rule = r.recurrenceRule();
            if (rule != null && at.toLocalDate().isBefore(from)) at = rule.nextAfter(from.atStartOfDay().minusMinutes(1));
            for (int i = 0; i < 40 && !at.toLocalDate().isAfter(to); i++) {
                if (!at.toLocalDate().isBefore(from) && at.getHour() >= a && at.getHour() < b) lines.merge(at, r.getContent(), (x, y) -> x + "; " + y);
                if (rule == null) break;
                at = rule.nextAfter(at);
            }
        }
        String title = "📅 " + (from.equals(to) ? VnFormat.dayName(from.getDayOfWeek()) + " " + DAY.format(from) : DAY.format(from) + " – " + DAY.format(to))
                + switch (part) { case "sang" -> " buổi sáng"; case "trua" -> " buổi trưa"; case "chieu" -> " buổi chiều"; case "toi" -> " buổi tối"; default -> ""; };
        if (lines.isEmpty()) return title + "\nBạn chưa có lịch nào.";
        var out = new StringBuilder(title);
        lines.entrySet().stream().limit(25).forEach(e -> out.append("\n").append(from.equals(to) ? VnFormat.time(e.getKey().toLocalTime()) : VnFormat.when(e.getKey(), today)).append(" — ").append(e.getValue()));
        return out.toString();
    }

    // ------------------------------------------------------------------ báo cáo, hỏi tiền

    static String period(String f, LocalDate today) {
        var days = Pattern.compile("\\b(\\d{1,3}) ngay (?:qua|gan day|vua roi)\\b").matcher(f);
        if (days.find()) return "từ " + DAY.format(today.minusDays(Math.max(0, Long.parseLong(days.group(1)) - 1))) + " đến " + DAY.format(today);
        var month = Pattern.compile("\\bthang (\\d{1,2})(?:/(\\d{4}))?\\b").matcher(f);
        if (month.find()) return month.group();
        if (f.matches(".*\\b(?:hom qua|hom wa|bua qua|bua wa|hqua|hqa|h qua|toi qua|sang qua)\\b.*|^qua .*")) return "hôm qua";
        if (f.matches(".*\\bhom kia\\b.*")) return "hôm kia";
        if (f.matches(".*\\b(?:tuan truoc|tuan roi|tuan vua roi)\\b.*")) return "tuần trước";
        if (f.matches(".*\\b(?:tuan nay|may hom nay|may bua nay|may ngay nay)\\b.*")) return "tuần này";
        if (f.matches(".*\\b(?:thang truoc|thang roi|thang vua roi)\\b.*")) return "tháng trước";
        if (f.matches(".*\\bthang\\b.*")) return "tháng này";
        if (f.matches(".*\\b(?:hom nay|bua nay|bua ni|hnay|nay)\\b.*")) return "hôm nay";
        return "";
    }

    private static final String HOW_MUCH = "(?:bao nhieu|bao nhiu|nhieu|nhiu|may dong|may tien|may|bn|bnh|the nao)(?: tien| dong)?(?: roi| the| nua| hen| ro)*";

    private Step questions(AppUser user, long account, String s, String f, String low, LocalDate today) {
        long uid = user.getId();
        if (MoneyLike.has(f) || f.matches(".*\\b(?:nhac|ghi chu|luu)\\b.*")) return null;
        String when = period(f, today);
        // Ngân sách
        String category = spending.categoryIn(f);
        if (f.matches(".*\\b(?:con duoc|duoc) (?:tieu|xai|chi)\\b.*") || f.matches(".*\\bcon(?: lai)? (?:bao nhieu|nhieu|bn)\\b.*\\bngan sach\\b.*|.*\\bngan sach\\b.*\\bcon\\b.*") && category != null)
            return Step.as(category == null ? "ngân sách" : "ngân sách " + category + " còn bao nhiêu?");
        if (f.matches(".*\\b(?:qua tay|vung tay|tieu nhieu qua|chi tieu (?:co )?on|tieu hoang)\\b.*") && f.matches(".*\\b(?:khong|chua|k|ko)$")) return Step.as("/taichinh");
        // Chuyến đi
        if (f.matches("tong(?: chi)?(?: ca)? chuyen(?: nay| di| di nay)?|(?:ca )?chuyen(?: di)? nay (?:het|ton|tieu)? ?" + HOW_MUCH)) return Step.as("tổng chi chuyến này");
        if (f.matches("(?:cac |may |nhung )?chuyen (?:di )?(?:truoc|cu|da di|truoc day)(?: cua (?:minh|toi))?|(?:xem )?(?:cac|may) chuyen(?: di)?(?: cua (?:minh|toi))?")) return Step.as("danh sách chuyến");
        // Ví
        if (f.matches("(?:vi nao|cai vi nao) (?:con )?(?:nhieu|it).*|(?:minh|toi) co (?:bao nhieu|may|nhung) vi(?: nao)?|(?:tong )?tien trong (?:cac |tat ca )?vi(?: .*)?")) return Step.as("danh sách ví");
        for (String wallet : spending.walletNames(uid))
            if (f.matches("(?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + " con(?: lai)? " + HOW_MUCH + "|(?:con|the|vay) (?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + "(?: thi sao| sao| the nao)?")) return Step.as("ví " + wallet + " còn bao nhiêu");
        // Nợ
        if (f.matches("(?:nhung )?ai (?:van |con )?chua tra(?: tien| no)?(?: cho)? (?:minh|toi|tui)|(?:nhung )?ai (?:dang |con )?(?:thieu|no) (?:tien )?(?:minh|toi|tui)")) return Step.as("ai nợ tôi?");
        if (f.matches("(?:no nan|cong no|tinh hinh no)(?: .*)?|(?:minh|toi) no hay (?:duoc|bi) no.*|(?:tong )?no hai chieu")) return Step.as("công nợ");
        if (f.matches("(?:khoan|cai|mon) no (?:kia|do|ay|nay|hoi nay|luc nay|vua roi)(?: con)?(?: lai)? " + HOW_MUCH)) {
            var all = spending.balances(uid);
            if (all.size() == 1) return Step.as(all.getFirst().receivable() ? all.getFirst().name() + " còn nợ tôi bao nhiêu?" : "tôi còn nợ " + all.getFirst().name() + " bao nhiêu?");
            return Step.as("công nợ");
        }
        // Vừa nói chuyện chi tiêu thì "hôm nay bao nhiêu" là hỏi tổng chi
        if (!when.isEmpty() && "S".equals(recent(account).last()) && f.matches("(?:the |vay |con )?(?:hom nay|hom qua|hom kia|nay|tuan nay|tuan truoc|thang nay|thang truoc) (?:la |het |tong )?bao nhieu(?: tien| roi)*")) return Step.as("tổng chi " + when);
        // Khoản lớn nhất, trung bình
        if (f.matches(".*\\b(?:khoan|muc|cai|thu) (?:nao|gi|chi)?.*\\b(?:lon nhat|nhieu nhat|ngon nhat|ton nhat|dat nhat|cao nhat|nhieu tien nhat)\\b.*|.*\\b(?:tieu|chi|ton|xai) (?:nhieu nhat|nhieu tien nhat) (?:vao|cho|o)?.*"))
            return biggest(uid, account, when.isEmpty() ? "tháng này" : when, today);
        if (f.matches(".*\\b(?:trung binh|binh quan)\\b.*\\b(?:tieu|chi|xai|ngay)\\b.*")) return Step.say(spending.average(uid, today));
        if (f.matches("(?:chi tieu |tieu |chi )?thang nay (?:chi |tieu |so |co )*(?:so )?voi thang truoc.*|so (?:sanh )?(?:chi tieu )?thang nay (?:voi|va) thang truoc.*"))
            return Step.as("tháng này tôi tiêu nhiều hơn tháng trước bao nhiêu");
        if (f.matches("(?:cho (?:minh |toi )?)?(?:xem )?(?:bao cao|tong ket|thong ke|tong hop)(?: chi tieu| thu chi)? (?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|thang \\d{1,2})(?: di)?")) return Step.as("thu chi " + when);
        if (f.matches("(?:cho (?:minh |toi )?)?(?:xem|liet ke|ke|cho xem) (?:lai )?(?:cac |nhung |tat ca |het )?(?:khoan|chi tieu|giao dich|mon)(?: chi| thu| tieu| chi tieu)? .*") && !when.isEmpty()
                || f.matches("(?:hom nay|hom qua|hom kia|tuan nay|tuan truoc|nay) " + ME + "?(?:da )?(?:tieu|chi|mua|xai) (?:nhung )?gi(?: roi)?")) return Step.as("chi tiết thu chi " + when);
        if (f.matches("^.*\\b(?:dot|xai|tieu|nuong|bay|chi)(?: het| mat| ton)* " + HOW_MUCH + "$") && category == null
                && !f.matches(".*\\b(?:thu|kiem|luong|no|vi|an uong|xang|dien|nha|so voi|neu|gia su|moi ngay)\\b.*")) return Step.as("tổng chi " + (when.isEmpty() ? "hôm nay" : when));
        return null;
    }

    Step biggest(long uid, long account, String when, LocalDate today) {
        var id = spending.largestId(uid, when, today);
        var old = recent(account);
        id.ifPresent(x -> remember(account, new Recent(old.reminder(), x, old.note(), "S", time.now().getEpochSecond()), 1800));
        topic(account, "Q", when);
        return Step.say(spending.largest(uid, when, today));
    }

    static final class MoneyLike {
        private static final Pattern P = Pattern.compile("\\d ?(?:k|tr\\d*k?|trieu|nghin|ngan|d|dong|₫)(?![\\p{L}\\d])");
        static boolean has(String f) { return P.matcher(f).find(); }
    }

    // ------------------------------------------------------------------ sổ cá nhân, tài liệu, ghi chú

    private Step notebook(long uid, String s, String f, String low) {
        Matcher m;
        // Tài liệu
        m = Pattern.compile("^(?:tim|kiem|mo|xem|lay)(?: giup| ho| lai| cho)*(?: minh| toi)? (?:file|tep|tai lieu|van ban)(?: ve)? (.+)$").matcher(f);
        if (m.matches()) return Step.as("tìm tài liệu " + s.substring(m.start(1)));
        m = Pattern.compile("^co (?:file|tep|tai lieu) (?:nao |gi )?(?:ve|lien quan den) (.+?)(?: khong| ko| k)?$").matcher(f);
        if (m.matches()) return Step.as("tìm tài liệu " + s.substring(m.start(1), m.end(1)));
        if (f.matches("(?:cho )?(?:minh |toi )?(?:xem )?(?:cac|nhung|danh sach) (?:tai lieu|file|tep)(?: da luu| cua (?:minh|toi))*")) return Step.as("danh sách tài liệu");
        if (f.matches(".*\\b(?:gui|luu|them|tai)\\b.*\\b(?:file|tep|pdf|tai lieu|word|excel)\\b.*") && (f.matches(".*\\b(?:lam sao|cach|the nao|duoc khong|doc duoc|nhu nao)\\b.*")))
            return Step.say("Bạn gửi thẳng tệp PDF, Word, Excel, TXT hoặc CSV (tối đa 1,8 MB) vào chat Telegram này. Mình lưu lại và tìm được theo nội dung, ví dụ “tìm tài liệu hợp đồng”.");
        // Hóa đơn, dự án, mục tiêu, thói quen
        if (f.matches("(?:thang nay )?(?:con )?(?:nhung |cac )?hoa don (?:nao )?(?:chua (?:dong|tra)|phai (?:dong|tra))(?: .*)?|(?:thang nay )?(?:con|co) hoa don nao.*")) return Step.as("hóa đơn tháng này");
        m = Pattern.compile("^(?:da )?(?:dong|tra|thanh toan)(?: xong)? (?:tien )?(.+?)(?: thang nay)?(?: roi| xong| xong roi)$").matcher(f);
        if (m.matches()) {
            for (String title : List.of(s.substring(m.start(1), m.end(1)), "tiền " + s.substring(m.start(1), m.end(1))))
                if (organizer.lookup(uid, "BILL", title).isPresent()) return Step.as("đã đóng " + title);
        }
        m = Pattern.compile("^(?:du an|tien do) (.+?) (?:toi dau|den dau|the nao|sao|ra sao|duoc bao nhieu)(?: roi)?(?: nhi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, "PROJECT", s.substring(m.start(1), m.end(1))).isPresent()) return Step.as("tiến độ dự án " + s.substring(m.start(1), m.end(1)));
        if (f.matches("(?:con )?(?:nhung )?viec (?:gi|nao)(?: chua xong| con lai)?(?: trong| cua)?(?: du an)?(?: nay)?|con viec gi chua xong(?: .*)?")) return Step.as("còn việc nào");
        m = Pattern.compile("^(?:" + ME + ")?(?:muon |dinh |can )?(?:de danh|tiet kiem|gom)(?: duoc)? " + AMT + " (?:de )?(?:mua |cho )?(.+?) trong (?:vong )?(\\d{1,2}) thang$").matcher(f);
        if (m.matches()) return Step.as("mục tiêu " + s.substring(m.start(2), m.end(2)) + " " + compact(s.substring(m.start(1), m.end(1))) + " trong " + m.group(3) + " tháng");
        m = Pattern.compile("^(?:bo|gop|them|dut|nap)(?: them)? " + AMT + " (?:vao |cho )(?:quy|heo|muc tieu) (.+)$").matcher(f);
        if (m.matches()) return Step.as("góp " + compact(s.substring(m.start(1), m.end(1))) + " vào quỹ " + s.substring(m.start(2)));
        m = Pattern.compile("^quy (.+?) (?:duoc|co|dang co|den dau)(?: " + HOW_MUCH + ")?(?: roi)?$").matcher(f);
        if (m.matches()) return Step.as("tiến độ quỹ " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:tao|lap|bat dau) (?:mot )?thoi quen (.+?)(?: moi ngay| hang ngay)?$").matcher(f);
        if (m.matches()) return Step.as("theo dõi thói quen " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:hom nay|nay|bua nay)(?: " + ME.strip() + ")? ?(?:da )?(.+?)(?: xong)?(?: roi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, "HABIT", s.substring(m.start(1), m.end(1))).isPresent()) return Step.as("hôm nay đã " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:" + ME + ")?(.+?) (?:duoc )?(?:may|bao nhieu) (?:ngay|hom|buoi)(?: lien tiep)?(?: roi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, "HABIT", s.substring(m.start(1), m.end(1))).isPresent()) return Step.as("thống kê thói quen");
        // Sinh nhật, liên hệ
        m = Pattern.compile("^(.+?) sinh nhat (?:la )?(?:khi nao|ngay nao|hom nao|bao gio|luc nao|ngay may)$").matcher(f);
        if (m.matches()) return Step.as("sinh nhật " + s.substring(0, m.end(1)) + " ngày nào?");
        m = Pattern.compile("^(?:con )?(?:(?:bao nhieu|may) (?:ngay|hom) nua|bao lau(?: nua)?)(?: la| thi)? (?:toi|den) sinh nhat (.+)$").matcher(f);
        if (m.matches()) return Step.as("còn bao lâu đến sinh nhật " + s.substring(m.start(1)));
        if (f.matches("(?:thang (?:nay|sau|toi)|sap toi|tuan nay) (?:co )?(?:sinh nhat )?(?:cua )?(?:ai|nhung ai).*sinh nhat.*|(?:thang (?:nay|sau|toi)|sap toi|tuan nay) (?:co )?sinh nhat (?:cua )?(?:ai|nhung ai).*|sinh nhat ai.*")) return Step.as("danh sách sinh nhật");
        m = Pattern.compile("^([\\p{L} ]{2,30}) la ai$").matcher(f);
        if (m.matches()) {
            var id = organizer.lookup(uid, "CONTACT", s.substring(m.start(1), m.end(1)));
            if (id.isPresent()) return Step.as("xem mục #" + id.get());
        }
        // Chuyến đi
        if (f.matches("(?:.*\\b(?:ve toi nha|ve nha|ve den nha|di ve)\\b.*[, ])?(?:ket thuc|dong|chot|xong|het) chuyen(?: di)?(?: .*)?|(?:(?:ve|toi nha|ve nha) roi[, ]+)(?:ket thuc|dong)(?: chuyen)?(?: .*)?")) return Step.as("kết thúc chuyến");
        m = Pattern.compile("^(?:" + ME + ")?(?:sap |chuan bi )?di (.+?)(?: \\d+ ngay)?,? (?:mo|tao|bat dau|lap) (?:so )?chuyen(?: di)?$").matcher(f);
        if (m.matches()) return Step.as("bắt đầu chuyến " + s.substring(m.start(1), m.end(1)));
        // Ghi chú không có từ "lưu"
        if (low.matches("(?U)^(?:bảo hành|hạn (?:dùng|sử dụng|nộp|đăng kiểm)|ngày bắt đầu|nhóm máu|số phòng|mã phòng|số ghế|số bàn|mật khẩu|cỡ giày|size) .+") && !f.matches(".*\\b(?:gi|nao|may|bao nhieu|dau|khi nao)$")
                && !f.matches(".*\\b(?:la gi|o dau|het han chua)\\b.*") && !ChatLanguage.password(s))
            return Step.as("ghi: " + s);
        // "mã cửa là 1234": con số này không phải tiền
        if (low.matches("(?U)^(?:mã|số) (?:cửa|cổng|khóa|khoá|phòng|nhà|két|tủ|vali|hợp đồng|đơn|đơn hàng|vé|khách hàng)\\b[\\p{L} ]{0,30}(?: là)? [\\p{L}\\d-]*\\d[\\p{L}\\d-]*$") && !MoneyLike.has(f))
            return Step.as("ghi: " + s);
        if (low.matches("(?U)^mật khẩu .+ (?:để|ghi|cất|nằm) (?:ở |trong |dưới |trên ).+") && !f.matches(".*\\bdau$")) return Step.as("ghi: " + s);
        m = Pattern.compile("^cho (?:minh |toi )?(?:xin )?(?:so|sdt|so dien thoai)(?: cua)? (?:ong |ba |anh |chi |co |chu |bac )?(.+)$|^so (?:dien thoai )?(?:cua )(.+)$").matcher(f);
        if (m.matches()) {
            int g = m.group(1) != null ? 1 : 2;
            return Step.as("/tim " + s.substring(m.start(g), m.end(g)));
        }
        return null;
    }

    /** Số tiền không có dấu phẩy: "thu 2,5tr" từng bị hiểu nhầm thành thứ Hai. */
    private String plain(String amount) {
        long v = spending.value(compact(amount));
        return v <= 0 ? compact(amount) : v % 1000 == 0 ? v / 1000 + "k" : v + "đ";
    }

    static String compact(String amount) { return amount.replaceAll("\\s+", ""); }

    // ------------------------------------------------------------------ sửa khoản vừa ghi

    private Step moneyEdits(AppUser user, long account, String s, String f, LocalDate today, boolean question) {
        long uid = user.getId();
        if (spending.awaiting(uid, account) && f.matches("(?:bi )?trung(?: roi)?(?:[, ].*)?|(?:ghi )?nham(?: roi)?")) return Step.as("hủy");
        // Đang chờ xác nhận thì mọi câu hủy, đồng ý, bổ sung thuộc về thao tác đó.
        if (question || f.matches(".*\\b(?:nhac|bao nhieu|ngan sach|han muc)\\b.*") || spending.awaiting(uid, account)) return null;
        var recent = recent(account);
        String spoken = MoneyWords.expand(s), g = ChatLanguage.fold(spoken);
        if ("D".equals(recent.last())) {
            var fix = Pattern.compile("^(?:a |ua )?(?:nham|ghi nham|quen|khong phai)(?: roi)?[, ]+(?:la |phai la )?" + AMT + "(?: co| moi dung| thoi| chu)?$").matcher(g);
            var last = spending.lastBalance(uid, account);
            if (fix.matches() && last.isPresent() && !spending.lastDebtWasPayment(uid, account)) return Step.as((last.get().receivable() ? last.get().name() + " nợ tôi " : "tôi nợ " + last.get().name() + " ") + compact(spoken.substring(fix.start(1), fix.end(1))));
        }
        var latest = spending.latest(uid, 20);
        if (latest.isEmpty()) return null;
        var current = "S".equals(recent.last()) ? latest.stream().filter(e -> e.id() == Objects.requireNonNullElse(recent.entry(), 0L)).findFirst().orElse(null) : null;
        // Nêu tên khoản: "sửa khoản ăn trưa thành 70k", "xăng là 90k", "xóa khoản ăn trưa"
        var named = Pattern.compile("^(?:sua|doi)(?: lai)? (?:khoan |tien |cai )?(.+?) (?:thanh|la|con|xuong|len) " + AMT + "$|^(?:khoan )?(.+?) (?:la|co|chi|het co) " + AMT + "(?: thoi| co| chu| moi dung)?$").matcher(g);
        if (named.matches()) {
            int a = named.group(1) != null ? 1 : 3;
            var hit = byLabel(latest, named.group(a));
            if (hit != null) return Step.as("sửa khoản #" + hit.id() + " " + compact(spoken.substring(named.start(a + 1), named.end(a + 1))));
        }
        named = Pattern.compile("^(?:xoa|bo|huy)(?: giup| di)? khoan (.+?)(?: di| giup minh)*$").matcher(f);
        if (named.matches() && !named.group(1).matches("(?:nay|do|kia|vua roi|vua ghi|hoi nay|luc nay|(?:chi|thu)?\\s?#?\\d+.*|dau tien|cuoi.*|thu .*)(?: .*)?")) {
            var hit = byLabel(latest, named.group(1));
            if (hit != null) {
                focus.put(account, RECENT, new Recent(recent.reminder(), hit.id(), recent.note(), "S", time.now().getEpochSecond()), time.now().getEpochSecond() + 1800);
                return Step.as("xóa khoản #" + hit.id());
            }
        }
        // "thịt 85 mới đúng": nêu tên khoản và số tiền đúng
        named = Pattern.compile("^(?:(?:a|ua|oi|uh|y|thoi) )*(?:(?:quen|nham|ghi nham|go nham|sai|sai roi|nham roi)[, ]+)?(?:khoan |tien |cai )?(\\p{L}.*?) (\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?) (?:moi dung|moi phai|co|chu|chu khong phai .+)$").matcher(g);
        if (named.matches()) {
            var hit = byLabel(latest, named.group(1));
            String value = compact(spoken.substring(named.start(2), named.end(2)));
            if (value.matches("\\d{1,3}") && hit != null) value = hit.amount() % 1000 == 0 && hit.amount() < 1_000_000 ? value + "k" : null;
            if (hit != null && value != null && (value.matches(".*\\D.*") || value.length() > 3)) return Step.as("sửa khoản #" + hit.id() + " " + value);
        }
        var batch = focus.get(account, BATCH, Batch.class);
        var together = batch == null ? List.<SpendingService.EntryView>of() : latest.stream().filter(e -> batch.ids().contains(e.id())).sorted(Comparator.comparingLong(SpendingService.EntryView::id)).toList();
        var all = Pattern.compile("^(?:(?:chuyen|doi) )?(?:ca|tat ca|het|toan bo)(?: (?:\\d{1,2}|hai|ba|bon|nam|may))?(?: (?:khoan|cai|mon))?(?: (?:do|nay|kia|vua roi))?(?: deu)? (?:la|sang|qua|ve|cua) (?:ngay )?" + PAST_DAY + "(?: co| chu| moi dung| ma)?$").matcher(f);
        if (all.matches() && together.size() > 1) {
            var day = pastDay(all.group(1), today);
            if (day == null) return Step.say("Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.");
            together.forEach(e -> spending.moveEntry(uid, e.id(), day));
            return Step.say("Đã chuyển " + together.size() + " khoản sang ngày " + DAY.format(day) + ": " + labels(together) + ".");
        }
        var one = Pattern.compile("^(?:khoan |tien |cai )?(\\p{L}.*?) (?:la|cua) (?:ngay )?" + PAST_DAY + "(?: co| chu| moi dung| ma)?$").matcher(f);
        if (one.matches() && byLabel(latest, one.group(1)) != null) {
            var day = pastDay(one.group(2), today);
            return Step.say(day == null ? "Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa." : spending.moveEntry(uid, byLabel(latest, one.group(1)).id(), day));
        }
        if (together.size() > 1 && "S".equals(recent.last()) && (current == null || batch.ids().contains(current.id())) && MOVED.matcher(f).matches()) {
            String day = s.substring(MOVED.matcher(f).replaceFirst("").length()).replaceFirst(F + ".*?((?:hôm|hom|bữa|bua) (?:qua|kia)|\\d{1,2}/\\d{1,2}).*", "$1");
            return Step.say("Bạn vừa lưu " + together.size() + " khoản cùng lúc: " + labels(together) + ".\n• Chuyển hết: nhắn “cả " + together.size() + " khoản là " + day
                    + "”\n• Chuyển một khoản: nhắn “" + together.getFirst().label() + " là " + day + "”\nChưa sửa gì.");
        }
        if (current == null) return null;
        String id = "#" + current.id();
        // Vẫn đang nói về khoản này thì dùng luồng sửa sẵn có, luôn cho xem trước. Đã đổi chủ đề thì gọi đúng mã.
        boolean live = spending.entryFocus(uid, account) == current.id();
        if (live && f.matches("(?:sua|doi)(?: lai)? (?:thanh )?\\d.*|a nham \\d.*")) return null;
        // Số tiền mới
        var fix = Pattern.compile("^(?:(?:a|ua|oi|uh|y|thoi) )*(?:(?:quen|nham|ghi nham|go nham|lon|ghi lon|sai|sai roi|nham roi|khong phai(?: \\S+){1,2}? ma(?: la)?|sua(?: lai)?(?: thanh)?|phai la|dung ra la|thuc ra(?: la)?|chinh lai(?: thanh)?)[, ]+)?"
                + "(?:la |thanh |con |co )?(\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?)(?: (?:moi dung|thoi|chu|co|moi phai|nha|chu khong phai .+))?$").matcher(g);
        if (fix.matches() && !g.matches("\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?")) {
            String value = compact(spoken.substring(fix.start(1), fix.end(1)));
            if (value.matches("\\d{1,3}")) value = current.amount() % 1000 == 0 && current.amount() < 1_000_000 ? value + "k" : null;
            if (value != null) return Step.as(live ? "sửa thành " + value : "sửa khoản " + id + " " + value);
        }
        // Cộng thêm vào khoản
        var add = Pattern.compile("^(?:them|cong)(?: them)? " + AMT + "(?: .+?)? (?:vao|cho) (?:khoan|cai|hoa don) (?:do|nay|kia|vua roi)$").matcher(g);
        if (add.matches()) return Step.as((live ? "sửa thành " : "sửa khoản " + id + " ") + (current.amount() + spending.value(compact(spoken.substring(add.start(1), add.end(1))))) + "đ");
        // Ngày khác
        var move = MOVED.matcher(f);
        if (move.matches()) {
            LocalDate day = pastDay(move.group(1), today);
            if (day == null) return Step.say("Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.");
            if (live) return Step.as("khoản này là " + (move.group(1).equals("hom qua") || move.group(1).equals("bua qua") ? "hôm qua" : DAY.format(day)));
            return Step.say(spending.moveEntry(uid, current.id(), day));
        }
        if (f.matches("(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? )?(?:la )?(?:khoan |tien )?thu (?:chu )?(?:khong phai|khong phai la) (?:khoan |tien )?chi.*")) return Step.say(spending.flipEntry(uid, current.id(), true));
        if (f.matches("(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? )?(?:la )?(?:khoan |tien )?chi (?:chu )?(?:khong phai|khong phai la) (?:khoan |tien )?thu.*")) return Step.say(spending.flipEntry(uid, current.id(), false));
        var tag = Pattern.compile("^(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? la|(?:xep|chuyen|doi)(?: no| khoan nay)? (?:vao|sang)(?: nhom| muc)?) (.+?)(?: (?:chu )?khong phai .+)?$").matcher(f);
        if (tag.matches()) {
            String category = spending.exactCategory(tag.group(1));
            if (category != null && live) return Step.as("khoản này là " + category);
            if (category != null) return Step.say(spending.tagEntry(uid, current.id(), category));
        }
        var rename = Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de)(?: khoan)?(?: (?:nay|do))? (?:thanh|sang|la) (.+)$").matcher(f);
        if (rename.matches()) return Step.as("sửa khoản " + id + " thành " + s.substring(rename.start(1)));
        if (f.matches("(?:(?:a |ua )?(?:ghi )?nham(?: roi)?[, ]+|thoi[, ]+|bi trung(?: roi)?[, ]+|trung roi[, ]+)?(?:xoa(?: bot)?(?: giup)?(?: mot| 1)?(?: (?:cai|khoan|giao dich))?|(?:bo|huy)(?: bot)?(?: giup)?(?: mot| 1)? (?:cai|khoan|giao dich))(?: (?:vua roi|vua ghi|nay|do|hoi nay|luc nay|di))*(?: giup minh| di)*|hoan tac|undo"))
            return Step.as("xóa khoản " + id);
        return null;
    }

    private static final String PAST_DAY = "(hom qua|hom kia|bua qua|\\d{1,2}/\\d{1,2})";
    private static final Pattern MOVED = Pattern.compile("^(?:(?:cai|khoan|may cai|may khoan)(?: (?:nay|do|kia|vua roi))?(?: (?:la|cua))?|(?:chuyen|doi)(?: no| (?:khoan|cai)(?: (?:do|nay))?)?(?: (?:sang|qua|ve|thanh|vao))|la) (?:ngay )?"
            + PAST_DAY + "(?: co| chu| moi dung| ma)?$");

    /** Ngày đã qua trong năm nay, null nếu sai hoặc ở tương lai. */
    static LocalDate pastDay(String word, LocalDate today) {
        if (word.equals("hom qua") || word.equals("bua qua")) return today.minusDays(1);
        if (word.equals("hom kia")) return today.minusDays(2);
        try {
            String[] p = word.split("/");
            var day = LocalDate.of(today.getYear(), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
            return day.isAfter(today) ? null : day;
        } catch (DateTimeException e) { return null; }
    }

    static String labels(List<SpendingService.EntryView> entries) {
        return String.join(", ", entries.stream().map(SpendingService.EntryView::label).toList());
    }

    static SpendingService.EntryView byLabel(List<SpendingService.EntryView> latest, String key) {
        String k = key.strip();
        if (k.length() < 2) return null;
        var exact = latest.stream().filter(e -> ChatLanguage.fold(e.label()).equals(k)).toList();
        if (exact.isEmpty()) exact = latest.stream().filter(e -> (" " + ChatLanguage.fold(e.label()) + " ").contains(" " + k + " ")).toList();
        return exact.size() == 1 ? exact.getFirst() : null;
    }

    // ------------------------------------------------------------------ giá vừa nghe

    private void heard(long account, String spoken, String g) {
        var m = Pattern.compile(AMT).matcher(g);
        if (!m.find()) return;
        String label = spoken.substring(0, m.start(1)).replaceAll(F + "\\b(?:đang|đó|này|kia|ấy|sale|còn|giá|giảm|xuống|lên|tới|chỉ|có|bán|nghe|nói|bảo|là|mới|vừa|tậu|mua|hết|tận)\\b", " ").replaceAll("[^\\p{L}\\d ]", " ").replaceAll("\\s+", " ").strip();
        if (label.length() < 2 || label.length() > 60) return;
        var old = focus.get(account, PRICES, Prices.class);
        var items = new ArrayList<Price>(old == null ? List.of() : old.items());
        items.addFirst(new Price(label, compact(spoken.substring(m.start(1), m.end(1)))));
        focus.put(account, PRICES, new Prices(List.copyOf(items.subList(0, Math.min(3, items.size())))), time.now().getEpochSecond() + 900);
    }

    /** "mình cũng mua luôn cái áo đó rồi" sau khi vừa nói giá: hỏi lại đúng giá đó, chỉ ghi khi người dùng xác nhận. */
    private Step bought(long account, String s, String f) {
        var buying = focus.get(account, BUYING, Price.class);
        if (buying != null) {
            focus.clear(account, BUYING);
            if (f.matches("dung|dung roi|dung the|phai|phai roi|u|uh|um|ok|oke|okie|dong y|co|chuan|xac nhan")) return Step.as("mua " + buying.label() + " " + buying.amount());
            String spoken = MoneyWords.expand(s);
            var other = Pattern.compile("^(?:khong[, ]+)?(?:la |co |chi |het |gia )*" + AMT + "(?: thoi| co)?$").matcher(ChatLanguage.fold(spoken));
            if (other.matches()) return Step.as("mua " + buying.label() + " " + compact(spoken.substring(other.start(1), other.end(1))));
        }
        var m = Pattern.compile("^" + ME + "?(?:cung |vua |moi |da |lai )*(?:mua|lay|chot|tau|sam)(?: luon)? (?:cai |con |chiec |doi |bo )?(.+?)(?: (?:do|nay|kia|ay))?(?: luon)? roi$").matcher(f);
        if (!m.matches() || MoneyLike.has(f)) return null;
        var prices = focus.get(account, PRICES, Prices.class);
        if (prices == null) return null;
        var words = Set.of(m.group(1).split(" ").length > 6 ? new String[]{} : Arrays.stream(m.group(1).split(" ")).distinct().toArray(String[]::new));
        for (var p : prices.items()) {
            if (Arrays.stream(ChatLanguage.fold(p.label()).split(" ")).noneMatch(w -> w.length() > 1 && !w.matches("cai|con|chiec") && words.contains(w))) continue;
            var item = new Price(s.substring(m.start(1), m.end(1)), p.amount());
            focus.put(account, BUYING, item, time.now().getEpochSecond() + 300);
            return Step.say("Bạn mua " + item.label() + " với giá " + money(spending.value(p.amount())) + " phải không? Nhắn “đúng” để ghi, hoặc gửi số tiền khác. Chưa ghi.");
        }
        return null;
    }

    // ------------------------------------------------------------------ ghi tiền

    private static final String THIRD = "(?:hàng xóm|người ta|bạn (?:mình|tôi|tui|cùng lớp|cùng phòng|gái|thân)?|đồng nghiệp|thằng bạn|con bạn|đứa bạn|sếp)";
    private static final Pattern NOT_MINE = Pattern.compile(F
            + "^(?:nghe (?:bảo|nói|đồn|đâu)|thấy (?:bảo|nói)|ước gì|giá như|giá mà|sang năm|năm sau|tuần sau|tháng sau)\\b.*"
            + "|.*\\b(?:bảo|kể|khoe|đồn|nói)(?: là| rằng)? (?:nó|cô ấy|anh ấy|chị ấy|hắn|họ|ổng|bả|cổ|ảnh)\\b.*"
            + "|^(?:nhà )?" + THIRD + "\\b(?!.*\\b(?:cho|tặng|trả|gửi|chuyển|ck|hộ|giúp|giùm|dùm|lì xì|thưởng)\\b).*\\b(?:mua|sắm|tậu|lương|trúng|kiếm|xây|được|bán|ăn)\\b.*"
            + "|.*\\b(?:ghen tị|than nghèo|kinh thật|ghê thật)\\b.*"
            + "|.*\\b(?:tăng|lên|giảm|xuống|sale|hạ)(?: giá)? (?:lên|còn|xuống|tới)\\b.*"
            + "|.*\\b(?:sắp|sẽ) (?:tăng|lên|giảm)\\b.*"
            + "|.*\\b(?:báo giá|niêm yết|rao bán|đang bán|đang sale)\\b.*"
            + "|^(?:tiền|giá|lương|xăng|điện|nước|vàng|phí|học phí)\\b.*\\b(?:lên|xuống|tăng|giảm)(?: (?:còn|tới|thành))? \\d.*"
            + "|.*\\btăng lương\\b.*|^.*\\btiền phạt\\b.*\\blà\\b.*"
            + "|^.*\\b(?:tầm này|dạo này|bây giờ|giờ)\\b.*\\b(?:khoảng|là|tận)\\b (?:\\d).*(?:ấy|đấy|cơ|rồi)?$");
    private static final Pattern NAMED_OTHER = Pattern.compile("^(?:(?:[Tt]hằng|[Cc]on) \\p{L}+|(?:[Cc]hị|[Aa]nh|[Cc]ô|[Cc]hú|[Bb]ác|[Bb]à|[Ôô]ng|[Ee]m) \\p{Lu}\\p{L}*) (?:mới |vừa |đã )?(?:mua|sắm|tậu|lương|trúng|kiếm|xây|được (?:thưởng|tặng|lĩnh|nhận|tăng))\\b(?!.*\\b(?:hộ|giúp|giùm|cho mình|cho tôi)\\b).*");
    private static final Pattern MEASURE = Pattern.compile(F + ".*\\d ?(?:k|nghìn|ngàn) (?:bước|km|cây số|chữ|lượt|view|like|follow|người|calo|gam|điểm)\\b.*");
    private static final Pattern DIALECT_QUESTION = Pattern.compile(F + ".*\\b(?:ăn|mua|tiêu|xài|làm|uống) (?:chi|gì|cái gì) mà (?:hết|tốn|mất|tận).*|.*\\b(?:sao|răng) (?:mà )?(?:hết|tốn|mất|đắt|mắc)\\b.*");

    private static final Pattern PAST_WEEKDAY = Pattern.compile(F + "\\b(?:thứ ([2-7]|hai|ba|tư|năm|sáu|bảy)|t([2-7])|(chủ nhật|cn)) (?:vừa rồi|vừa qua|tuần trước|tuần rồi|hôm rồi)\\b");

    private Step money(long uid, long account, String s, String f, String low, boolean question, LocalDate today) {
        if (f.matches(".*\\b(?:nhac|bao thuc|ghi chu|luu lai|dat lich)\\b.*") || question) return null;
        var weekday = PAST_WEEKDAY.matcher(s);
        if (weekday.find()) {
            int d = weekday.group(3) != null ? 7 : weekday.group(2) != null ? Integer.parseInt(weekday.group(2)) - 1 : weekday.group(1).matches("\\d") ? Integer.parseInt(weekday.group(1)) - 1
                    : List.of("hai", "ba", "tư", "năm", "sáu", "bảy").indexOf(TextNormalizer.lower(weekday.group(1))) + 1;
            var day = today.with(java.time.temporal.TemporalAdjusters.previous(DayOfWeek.of(d)));
            if (TextNormalizer.lower(weekday.group()).matches(".*tuần (?:trước|rồi)")) day = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1).plusDays(d - 1);
            s = (s.substring(0, weekday.start()) + day.format(DateTimeFormatter.ofPattern("d/M/yyyy")) + s.substring(weekday.end())).strip();
            f = ChatLanguage.fold(s);
            low = TextNormalizer.lower(s);
        }
        String original = s;
        // "ngày 20 đóng tiền": bỏ dấu thì "đóng" trùng "đồng", từng bị ghi thành 20 đồng
        s = s.replaceAll(F + "(?<=\\d) đóng\\b", " nộp");
        String spoken = MoneyWords.expand(s), g = ChatLanguage.fold(spoken);
        var onDay = Pattern.compile(F + "\\b(?:ngày|hôm) (\\d{1,2})\\b(?! ?(?:/|-|tháng|k\\b|nghìn|ngàn|triệu|tr\\b|đồng|đ\\b|củ|lít|người|cái|lần|ly|km))").matcher(spoken);
        if (MoneyLike.has(g) && onDay.find() && !g.matches(".*\\b(?:moi thang|hang thang|moi ngay|hoa don|muc tieu|no|vay|muon)\\b.*")) {
            int d = Integer.parseInt(onDay.group(1));
            if (d >= 1 && d <= today.getDayOfMonth()) {
                spoken = spoken.substring(0, onDay.start()) + d + "/" + today.getMonthValue() + spoken.substring(onDay.end());
                g = ChatLanguage.fold(spoken);
            } else if (d <= 31)
                return Step.say("Ngày " + d + " tháng này chưa tới nên mình chưa ghi. Nếu đã trả tháng trước, gửi lại kèm tháng, ví dụ “" + d + "/" + today.minusMonths(1).getMonthValue()
                        + " …”. Muốn được nhắc, nhắn “nhắc tôi ngày " + d + " …”.");
        }
        // Ngày chi mơ hồ: ghi vào hôm nay là sai, nên hỏi lại
        if (MoneyLike.has(g) && low.matches("(?U).*\\b(?:cuối tuần trước|cuối tuần rồi|cuối tuần vừa rồi|tuần trước|tuần rồi|hôm nọ|hôm trước|bữa trước|mấy hôm trước|mấy bữa trước|dạo trước|hồi trước|tháng trước|đầu tháng|đầu tuần)\\b.*")
                && !g.matches(".*\\b(?:no|vay|muon|luong|ngan sach|han muc)\\b.*"))
{
            var vague = Pattern.compile("(?iuU)\\b(?:cuối tuần trước|cuối tuần rồi|cuối tuần vừa rồi|tuần trước|tuần rồi|hôm nọ|hôm trước|bữa trước|mấy hôm trước|mấy bữa trước|dạo trước|hồi trước|tháng trước|đầu tháng|đầu tuần)\\b").matcher(s);
            String template = vague.find() ? "{} " + (s.substring(0, vague.start()) + " " + s.substring(vague.end())).replaceAll("\\s+", " ").strip() : "{} " + s;
            var saturday = today.with(java.time.temporal.TemporalAdjusters.previous(DayOfWeek.MONDAY)).minusDays(2);
            if (today.getDayOfWeek() == DayOfWeek.MONDAY) saturday = today.minusDays(2);
            boolean weekend = low.contains("cuối tuần");
            LocalDate a = weekend ? saturday : today.minusDays(1), b = weekend ? saturday.plusDays(1) : today.minusDays(2);
            var short_ = DateTimeFormatter.ofPattern("d/M");
            return new Step(null, ask(account, "Khoản này là ngày nào? Bấm chọn hoặc gửi ngày, ví dụ “12/12”. Chưa ghi.", template,
                    new Option(VnFormat.dayName(a.getDayOfWeek()) + " " + a.format(short_), template.replace("{}", a.format(short_))),
                    new Option(VnFormat.dayName(b.getDayOfWeek()) + " " + b.format(short_), template.replace("{}", b.format(short_)))));
        }
        boolean has = MoneyLike.has(g);
        var slang = Pattern.compile("(?:^|.* )(\\d+ ?cành)(?: thôi| rồi)?$").matcher(low);
        if (!has && slang.matches())
            return Step.say("“" + slang.group(1) + "” là bao nhiêu tiền? Từ này mỗi nơi hiểu một khác nên mình chưa ghi. Bạn gửi lại cả câu với số tiền, ví dụ “"
                    + s.substring(0, slang.start(1)).strip() + " 100k”.");
        if (!has && f.matches("^(?:ca phe|cafe|cf|com|pho|bun|banh mi|tra sua|tra da|gui xe|rau|thit|do an) (?:.* )?\\d{2,3}$")) return Step.as("mua " + s);
        if (!has) return spoken.equals(original) ? debtWithoutAmount(uid, account, s, f) : Step.as(spoken);
        spoken = spoken.replaceFirst(F + "(\\d ?(?:k|tr\\d*|đ|triệu|nghìn))/(?:tháng|năm|quý|kỳ)(?=.*\\b(?:đã|rồi|xong|vừa)\\b)", "$1");
        g = ChatLanguage.fold(spoken);
        // "nó mua xe 200k": bỏ dấu thì "nó" trùng "nợ", từng bị ghi thành khoản nợ
        if (low.matches("(?U)^(?:nó|hắn|ổng|bả) .*")) return Step.say("Mình chưa rõ “" + low.split(" ")[0] + "” là ai nên chưa ghi. Bạn nói tên giúp mình, ví dụ “Nam trả 200k” hoặc “Nam mượn 200k”.");
        // Không ai chi 20 đồng: thường là 20 nghìn nói tắt, hoặc con số không phải tiền
        var coins = Pattern.compile("(?<![\\d.,])([1-9]\\d{0,2}) ?(?:dong|d|₫)(?![\\p{L}\\d])").matcher(g);
        if (coins.find() && Integer.parseInt(coins.group(1)) < 500)
            return Step.say("Bạn muốn nói " + coins.group(1) + " đồng hay " + coins.group(1) + " nghìn? Gửi lại cả câu với số tiền đầy đủ, ví dụ “" + coins.group(1) + "k”. Chưa ghi.");
        if (MEASURE.matcher(low).matches()) return Step.say("Con số này có vẻ không phải tiền nên mình chưa ghi gì.");
        if (DIALECT_QUESTION.matcher(low).matches()) return Step.say("Mình hiểu đây là câu hỏi nên chưa ghi. Muốn ghi khoản này, bạn nhắn ví dụ “ăn trưa 70k”.");
        if (NOT_MINE.matcher(low).matches() || NAMED_OTHER.matcher(s).matches()) {
            heard(account, spoken, g);
            return Step.say("Câu này có vẻ không phải khoản tiền bạn vừa thu hay chi nên mình chưa ghi. Nếu đúng là của bạn, nhắn “chi …” hoặc “thu …” kèm số tiền nhé.");
        }
        // "tháng 11 nộp thuế 500k": tháng khác tháng này thì chưa rõ ngày
        var month = Pattern.compile("^thang (\\d{1,2})\\b(?!/).*").matcher(g);
        if (month.matches() && Integer.parseInt(month.group(1)) != today.getMonthValue())
            return Step.say("Khoản này là ngày nào? Bạn gửi lại kèm ngày để ghi đúng, ví dụ “15/" + month.group(1) + " nộp thuế 500k”. Chưa ghi.");
        // "sửa điện thoại 300k" là đi sửa đồ, không phải sửa khoản đã ghi
        var repair = Pattern.compile("^sua (?!.*\\bthanh\\b)(?!khoan\\b|lai\\b|dong\\b|cai\\b|so\\b|tien\\b|[#\\d])(.+?) (?:het )?" + AMT + "$").matcher(g);
        if (repair.matches() && low.startsWith("sửa ") && byLabel(spending.latest(uid, 50), repair.group(1)) == null) return Step.as("chi " + spoken);
        Step step = debts(uid, spoken, g);
        if (step == null) step = splits(spoken, g);
        if (step == null) step = budgetsAndWallets(uid, account, spoken, g);
        if (step == null) step = priced(spoken, g);
        if (step == null) step = income(uid, spoken, g);
        if (step == null) step = items(spoken, g);
        if (step != null) return step;
        // Câu chi tiền mở đầu bằng từ của sổ cá nhân ("sinh nhật bạn hết 800k") phải vào sổ chi
        if (g.matches("^(?:sinh nhat|du an|thoi quen|tai lieu) .*\\b(?:het|ton|mat)\\b.*")) return Step.as("chi " + spoken);
        return spoken.equals(original) ? null : Step.as(spoken);
    }

    private static String person(String name) {
        return name.strip().replaceFirst(F + "^(?:thằng|con|mụ|ông|tạm|cho|của) (?=\\p{L})", "").strip();
    }

    private static final String NAME = "((?:(?:thang|con|chi|anh|co|chu|bac|ba|ong|em|mu|quan|me|bo|sep|ban|vo|chong) )?(?:(?:co|chu|bac|ba|ong|chi|anh) )?[a-z]+(?: [a-z]+)??)";

    private Step debts(long uid, String s, String g) {
        if (g.matches(".*\\b(?:hoi vay|hoi muon|dinh|se|chua|khong|neu|tra gop|lai suat)\\b.*")) return null;
        var m = Pattern.compile("^(?:" + ME + ")?(?:vua |da |moi )?cho " + NAME + " (?:vay|muon)(?: tam| them)? " + AMT + "(?: tien .*|( (?:hom qua|hom kia|\\d{1,2}/\\d{1,2})))?$").matcher(g);
        if (m.matches()) return Step.as(lend(uid, s, m, 1, 2) + (m.group(3) == null ? "" : s.substring(m.start(3), m.end(3))));
        m = Pattern.compile("^(?:" + ME + ")(?:con |dang )?(?:thieu|no) (?:tien )?" + NAME + " " + AMT + "(?: tien .*)?$").matcher(g);
        if (m.matches()) return Step.as("tôi nợ " + person(s.substring(m.start(1), m.end(1))) + " " + compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^(?:" + ME + ")?(?:vua |moi |da )?(?:vay|muon)(?: tam)?(?: cua| tien)? " + NAME + " " + AMT + "$").matcher(g);
        if (m.matches() && !m.group(1).matches("them|tam|tien|toi|minh|cua") && !g.contains("vay them")) return Step.as("vay của " + person(s.substring(m.start(1), m.end(1))) + " " + compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^" + NAME + " (?:dang |con |vua |moi )?(?:thieu|muon|vay)(?: them)? (?:tien )?(?:cua )?(?:toi|minh|tui) " + AMT + "(?: tien .*)?$|^" + NAME + " (?:muon|vay) them " + AMT + "$").matcher(g);
        if (m.matches()) {
            int a = m.group(1) != null ? 1 : 3;
            if (a == 3 && balance(uid, s.substring(m.start(3), m.end(3)), true) == null) return null;
            return Step.as(lend(uid, s, m, a, a + 1));
        }
        m = Pattern.compile("^" + NAME + " cung (?:vay|muon)(?: (?:minh|toi|tui))? " + AMT + "$").matcher(g);
        if (m.matches() && spending.balances(uid).stream().anyMatch(SpendingService.Balance::receivable)) return Step.as(lend(uid, s, m, 1, 2));
        m = Pattern.compile("^" + NAME + " (?:da |vua |moi )?(?:tra|dua|gui|chuyen|ck|chuyen khoan|thanh toan)(?: bot| truoc| lai)?(?: (?:cho )?(?:minh|toi|tui))? " + AMT + "(?: roi)?$").matcher(g);
        if (m.matches() && !TextNormalizer.lower(s).matches("(?U).*\\blãi\\b.*")) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return Step.as(due.name() + " trả tôi " + compact(s.substring(m.start(2), m.end(2))));
        }
        m = Pattern.compile("^(?:" + ME + ")?(?:da )?tra (?:cho )?" + NAME + " " + AMT + "$").matcher(g);
        if (m.matches()) {
            var owe = balance(uid, s.substring(m.start(1), m.end(1)), false);
            long n = spending.value(compact(s.substring(m.start(2), m.end(2))));
            if (owe != null && n > owe.amount()) return Step.say("Bạn chỉ còn nợ " + owe.name() + " " + money(owe.amount()) + ", số này vượt " + money(n - owe.amount())
                    + ". Chưa ghi. Muốn trả hết, nhắn “đã trả hết nợ " + owe.name() + "”.");
        }
        if (g.matches(".*\\btra [a-z ]+ " + AMT + " (?:voi|va|,|roi) (?:tra )?[a-z ]+ " + AMT + "$"))
            return Step.say("Bạn tách từng lần trả giúp mình, mỗi người một câu, ví dụ “đã trả Huy 200k”. Chưa ghi.");
        m = Pattern.compile("^" + NAME + " (?:tra|ung|dong|mua)(?: tien)? (?:ho|giup|gium|dum) (?:toi|minh|tui)(?: tien)?(?: .+?)? " + AMT + "$").matcher(g);
        if (m.matches()) return Step.as("vay của " + person(s.substring(m.start(1), m.end(1))) + " " + compact(s.substring(m.start(2), m.end(2))));
        return null;
    }

    private String lend(long uid, String s, Matcher m, int who, int sum) {
        String name = person(s.substring(m.start(who), m.end(who))), amount = compact(s.substring(m.start(sum), m.end(sum)));
        var due = balance(uid, name, true);
        return due == null ? name + " mượn tôi " + amount : "cho " + due.name() + " vay thêm " + amount;
    }

    private SpendingService.Balance balance(long uid, String name, boolean receivable) {
        String key = ChatLanguage.fold(person(name));
        return spending.balances(uid).stream().filter(b -> b.receivable() == receivable && ChatLanguage.fold(b.name()).equals(key)).findFirst().orElse(null);
    }

    /** "Nam trả hết rồi", "trả Huy một nửa rồi", "xóa nợ cho Nam" */
    private Step debtWithoutAmount(long uid, long account, String s, String f) {
        if (!f.matches(".*\\b(?:tra|xoa no|bo no)\\b.*") || f.matches(".*\\b(?:chua|khong|se|dinh|ai|bao nhieu)\\b.*")) return null;
        if (f.matches("(?:" + ME + ")?(?:da |vua )?tra (?:het|xong)(?: no)?(?: roi)?")) {
            var owed = spending.balances(uid).stream().filter(b -> !b.receivable()).toList();
            if (owed.size() == 1) return Step.as("đã trả hết nợ " + owed.getFirst().name());
        }
        var m = Pattern.compile("^" + NAME + " (?:da )?tra (?:het|xong|du)(?: no| tien)?(?: (?:cho )?(?:toi|minh|tui))?(?: roi)?$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return Step.as(due.name() + " trả tôi " + due.amount() + "đ");
        }
        m = Pattern.compile("^" + NAME + " (?:da |vua |moi )?tra(?: (?:toi|minh|tui))?(?: duoc)?(?: mot| 1)? nua(?: so no| tien| so tien)?(?: roi)?$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return Step.as(due.name() + " trả tôi " + due.amount() / 2 + "đ");
        }
        // "Lan trả rồi": bộ sổ nợ luôn hỏi lại trước khi đóng cả khoản
        m = Pattern.compile("^" + NAME + " (?:da |vua |moi )?tra(?: tien| no)?(?: (?:cho )?(?:toi|minh|tui))? roi$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return Step.as(due.name() + " trả tôi " + due.amount() + "đ");
        }
        m = Pattern.compile("^(?:" + ME + ")?(?:da |vua )?tra (?:het|xong)(?: no)?(?: cho)? " + NAME + "(?: roi)?$").matcher(f);
        if (m.matches()) {
            String name = s.substring(m.start(1), m.end(1)).replaceFirst(F + " rồi$", "");
            if (balance(uid, name, false) != null) return Step.as("đã trả hết nợ " + balance(uid, name, false).name());
        }
        m = Pattern.compile("^(?:" + ME + ")?(?:da |vua )?tra (?:cho )?" + NAME + " (?:duoc )?(?:mot )?nua(?: so no)?(?: roi)?$").matcher(f);
        if (m.matches()) {
            var owe = balance(uid, s.substring(m.start(1), m.end(1)), false);
            if (owe != null) return Step.as("đã trả " + owe.name() + " " + owe.amount() / 2 + "đ");
        }
        m = Pattern.compile("^(?:xoa|bo|tha)(?: het)? no (?:cho |cua )?" + NAME + "$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return Step.say(due.name() + " còn nợ bạn " + money(due.amount()) + ". Bot chưa có thao tác xóa nợ riêng. Để đóng khoản này, nhắn “" + due.name() + " trả tôi " + due.amount() + "đ”. Chưa đổi gì.");
        }
        return null;
    }

    static String money(long n) { return String.format(Locale.GERMANY, "%,d đ", n); }

    private static final Pattern PEOPLE = Pattern.compile("^(?:\\p{L}+(?: \\p{L}+)?)(?:(?:, ?| và | với | cùng | )(?:\\p{L}+(?: \\p{L}+)?))*$");

    private Step splits(String s, String g) {
        // "ứng tiền vé xe cho Tú 250k", "mình trả hộ Lan vé phim 120k"
        var m = Pattern.compile("^(?:" + ME + ")?(?:vua |da )?(?:ung|tra ho|mua ho|dong ho|tra giup)(?: tien)?(?: .+?)? cho " + NAME + " " + AMT + "$").matcher(g);
        if (m.matches() && !g.startsWith("dong ho ")) return Step.as("ứng hộ " + person(s.substring(m.start(1), m.end(1))) + " " + compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile(F + "^(?:(?:tôi|mình|tui|t) )?(?:vừa |đã )?(?:trả hộ|trả giúp|mua hộ|ứng cho) ((?-i:\\p{Lu})\\p{L}*)(?: [^\\d]+)? (\\d\\S*)$").matcher(s);
        if (m.matches()) return Step.as("ứng hộ " + m.group(1) + " " + m.group(2));
        if (!g.matches(".*\\b(?:chia|share|con lai (?:minh|toi)|cung chia)\\b.*") || g.matches(".*\\b(?:chia tay|tinh ca (?:toi|minh)|ca toi|ca minh)\\b.*") || g.matches("^toi tra .* chia deu toi.*")) return null;
        var sum = Pattern.compile(AMT).matcher(g);
        if (!sum.find()) return null;
        String amount = compact(s.substring(sum.start(1), sum.end(1)));
        // Có phần riêng của từng người: "mình trả 500k tiền ăn, Nam 200k còn lại mình"
        var portion = Pattern.compile("^(?:" + ME + ")?(?:tra|chi|thanh toan) " + AMT + "(?: (.+?))?, ?" + NAME + " " + AMT + ",? con lai (?:minh|toi|tui)$").matcher(g);
        long rest = portion.matches() ? spending.value(amount) - spending.value(compact(s.substring(portion.start(4), portion.end(4)))) : 0;
        if (rest > 0)
            return Step.say("Khoản này gồm phần của bạn " + money(rest) + " và phần trả giúp " + person(s.substring(portion.start(3), portion.end(3))) + " " + money(spending.value(compact(s.substring(portion.start(4), portion.end(4)))))
                    + ". Bạn gửi hai câu giúp mình: “chi " + rest / 1000 + "k " + (portion.group(2) == null ? "phần của mình" : s.substring(portion.start(2), portion.end(2))) + "” và “ứng hộ "
                    + person(s.substring(portion.start(3), portion.end(3))) + " " + compact(s.substring(portion.start(4), portion.end(4))) + "”. Chưa ghi.");
        var tail = Pattern.compile(F + "\\b(?:chia|share)\\b(?: đều| đôi)?(?: (?:cho|ra|làm))?(?: (\\d{1,2})(?: người| phần)?)?(?: (?:với|cho|cùng|gồm))?(.*)$").matcher(s);
        if (!tail.find()) return null;
        String after = tail.group(2).replaceAll(F + "\\b(?:nhé|nha|đi)\\b", "").replaceFirst(AMT, "").strip();
        String head = (s.substring(0, tail.start())).strip();
        if (s.toLowerCase(Locale.ROOT).startsWith("share ")) {
            var share = Pattern.compile(F + "^share (?:tiền )?(.+?) \\S*\\d\\S* (?:với|cùng) (.+)$").matcher(s);
            if (!share.matches()) return null;
            head = share.group(1);
            after = share.group(2);
        }
        String label = head.replace(s.substring(sum.start(1), sum.end(1)), " ").replaceAll(F + "\\b(?:mình|tôi|tui|t) (?:vừa |đã )?(?:trả|thanh toán|chi)\\b|^(?:trả|chi) |\\b(?:hết|tiền)\\b|,", " ").replaceAll("\\s+", " ").strip();
        if (label.isEmpty()) label = "tiền chung";
        if (after.isEmpty()) {
            if (tail.group(1) == null) return null;
            long total = spending.value(amount);
            return Step.say("Mỗi người " + money(total / Integer.parseInt(tail.group(1))) + ". Để ghi, cho mình biết tên những người còn lại, ví dụ “mình trả " + amount + " " + label + " chia đều với Nam, Lan”. Chưa ghi.");
        }
        if (!PEOPLE.matcher(after).matches()) return null;
        // "Nam Hùng mình" không có dấu phẩy: mỗi từ viết hoa là một người
        String listed = after.matches(".*(?:,| và | với | cùng ).*") ? after : after.matches("(?:\\p{Lu}\\p{L}*|mình|tôi|tui)(?: (?:\\p{Lu}\\p{L}*|mình|tôi|tui))+") ? after.replace(" ", ", ") : after;
        var names = new LinkedHashSet<String>();
        for (String name : listed.split(F + ", ?| và | với | cùng ")) {
            String n = name.strip();
            if (n.isEmpty() || n.matches(F + "mình|tôi|tui|t|tớ")) continue;
            names.add(person(n));
        }
        if (names.isEmpty()) return null;
        if (tail.group(1) != null && Integer.parseInt(tail.group(1)) != names.size() + 1)
            return Step.say("Bạn chia " + tail.group(1) + " người nhưng mình thấy " + names.size() + " tên ngoài bạn. Bạn ghi lại danh sách giúp mình. Chưa ghi.");
        return Step.as("tôi trả " + amount + " " + label + " chia đều tôi, " + String.join(", ", names));
    }

    private Step budgetsAndWallets(long uid, long account, String s, String g) {
        String category = spending.categoryIn(g);
        var m = Pattern.compile("^(?:(?:thang nay|moi thang|hang thang) )?(?:(?:cho phep|chi|chi duoc|chi cho phep|gioi han|canh bao(?: (?:minh|toi))?(?: khi| neu)?) )?(?:.*?)(?:toi da|khong qua|qua|vuot|vuot qua|gioi han|chi tieu|chi duoc tieu) " + AMT + "(?: .*)?$").matcher(g);
        boolean cap = g.matches(".*\\b(?:toi da|khong qua|gioi han|canh bao|cho phep)\\b.*") || g.matches("(?:thang nay|moi thang|hang thang) chi (?:duoc )?tieu " + AMT + "(?: thoi| cho .*| .*)?");
        if (cap && m.matches()) return Step.as("đặt ngân sách " + (category == null ? "tất cả" : category) + " " + compact(s.substring(m.start(1), m.end(1))));
        m = Pattern.compile("^dat (?:han muc|ngan sach) (.+?) " + AMT + " (?:mot|1|moi|hang) thang$").matcher(g);
        if (m.matches()) return Step.as("đặt ngân sách " + s.substring(m.start(1), m.end(1)) + " " + compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^(?:nang|tang|giam|ha|doi|sua)(?: no)?(?: len| xuong| thanh| con)+ " + AMT + "$").matcher(g);
        String focused = spending.budgetFocus(uid, account);
        if (m.matches() && focused != null) return Step.as("đặt ngân sách " + focused + " " + compact(s.substring(m.start(1), m.end(1))));
        m = Pattern.compile("^((?:tao|mo|them) vi .+?) (?:co|voi|so du) " + AMT + "$").matcher(g);
        if (m.matches()) return Step.as(s.substring(0, m.end(1)) + " " + compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^(?:rut|chuyen|nap) " + AMT + " (?:tu )(?:vi )?(.+?) (?:ve|ra|sang|qua|vao|den|thanh) (?:vi )?(.+)$").matcher(g);
        if (m.matches()) return Step.as("chuyển " + compact(s.substring(m.start(1), m.end(1))) + " từ ví " + s.substring(m.start(2), m.end(2)) + " sang ví " + s.substring(m.start(3)));
        for (String wallet : spending.walletNames(uid)) {
            var out = Pattern.compile("^(?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + " (?:chuyen|rut) " + AMT + " (?:qua|sang|ra|ve|vao) (?:vi )?(.+)$").matcher(g);
            if (out.matches()) return Step.as("chuyển " + compact(s.substring(out.start(1), out.end(1))) + " từ ví " + wallet + " sang ví " + s.substring(out.start(2)));
            var by = Pattern.compile("^(.+) (?:bang|qua|tu|vao) " + Pattern.quote(ChatLanguage.fold(wallet)) + "$").matcher(g);
            if (by.matches()) return Step.as(s.substring(0, by.end(1)) + " từ ví " + wallet);
        }
        return null;
    }

    /** "3 cái áo mỗi cái 150k", "2 vé xem phim 90k một vé": tính ra tổng. */
    private Step priced(String s, String g) {
        var m = Pattern.compile("^(.*?)\\b(\\d{1,3}) (.+?),? (?:moi (?:cai|chiec|ve|ly|hop|kg|can|phan|suat|goi|nguoi)|gia) " + AMT + "$|^(.*?)\\b(\\d{1,3}) (.+?),? " + AMT + " (?:mot|1|moi) (?:cai|chiec|ve|ly|hop|kg|can|phan|suat|goi|nguoi)$").matcher(g);
        if (!m.matches()) return null;
        int o = m.group(2) != null ? 0 : 4;
        long count = Long.parseLong(m.group(o + 2)), each = spending.value(compact(s.substring(m.start(o + 4), m.end(o + 4))));
        if (count < 2 || each <= 0) return null;
        String verb = s.substring(m.start(o + 1), m.end(o + 1)).strip();
        return Step.as((verb.isEmpty() ? "mua" : verb) + " " + s.substring(m.start(o + 3), m.end(o + 3)) + " " + count * each + "đ");
    }

    private Step income(long uid, String s, String g) {
        var m = Pattern.compile("^(?:me|bo|ba|cha|ong|ba|chu|bac|co|anh|chi)(?: [a-z]+)? (?:cho|bieu|tang) " + AMT + " .+$").matcher(g);
        if (m.matches() && !g.matches(".*\\b(?:muon|vay)\\b.*")) return Step.as("thu " + plain(s.substring(m.start(1), m.end(1))) + " " + s.substring(0, m.start(1)).strip());
        m = Pattern.compile("^(?:vua |moi |da )?thu (?:duoc )?tien (.+?) " + AMT + "$").matcher(g);
        if (m.matches() && !m.group(1).matches(".*\\bno\\b.*") && s.matches(F + "^(?:vừa |mới |đã )?thu .*")) return Step.as("thu " + plain(s.substring(m.start(2), m.end(2))) + " tiền " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:cong ty|sep|ben .+?) (?:vua |moi |da )?tra (?:tien )?(.+?) " + AMT + "$").matcher(g);
        if (m.matches()) return Step.as("thu " + plain(s.substring(m.start(2), m.end(2))) + " tiền " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:duoc )?hoan tien (.+?) " + AMT + "$").matcher(g);
        if (m.matches() && byLabel(spending.latest(uid, 50), m.group(1)) == null) return Step.as("thu " + plain(s.substring(m.start(2), m.end(2))) + " hoàn tiền " + s.substring(m.start(1), m.end(1)));
        return null;
    }

    private static final Pattern PIECE = Pattern.compile("(.+?)[ :]" + AMT + "(?:[ ,;+]+|$)");

    /** "mua rau 15k thịt 80k trứng 35k": mỗi số tiền một dòng để bot hiện bản xem trước. */
    private Step items(String s, String g) {
        var whole = Pattern.compile("^(.+?) (?:het )?" + AMT + ",? (?:gom|bao gom|trong do)(?: co)? (.+)$").matcher(g);
        if (whole.matches()) return Step.as("tổng " + compact(s.substring(whole.start(2), whole.end(2))) + " gồm " + s.substring(whole.start(3)));
        var amounts = Pattern.compile(AMT).matcher(g);
        int n = 0;
        while (amounts.find()) n++;
        if (n < 2 || g.matches(".*\\b(?:gom|trong do|bao gom|tong|con lai|tu .* den|chia|no|vay|muon|tra lai|giam|thieu|khoang|hoac|hay|neu|thue|tru|luong|thuong|thu|nhan|ung|rut|atm)\\b.*")) return null;
        String body = s.contains(":") && !g.substring(0, g.indexOf(':')).matches(".*\\d.*") ? s.substring(s.indexOf(':') + 1).strip() : s;
        var lines = new ArrayList<String>();
        var m = PIECE.matcher(ChatLanguage.fold(body));
        int end = 0;
        while (m.find() && m.start() == end) {
            String label = body.substring(m.start(1), m.end(1)).replaceFirst(F + "^(?:và|với|rồi|cộng|\\+|,)\\s*", "").replaceFirst(":$", "").strip();
            if (!label.matches(".*\\p{L}{2,}.*")) return null;
            lines.add((label.matches(F + "^(?:hôm qua|hôm kia|hôm nay|sáng|trưa|tối|chi|mua|ăn|uống|\\d{1,2}/).*") ? "" : "chi ") + label + " " + compact(body.substring(m.start(2), m.end(2))));
            end = m.end();
        }
        return end < body.length() || lines.size() != n ? null : Step.as(String.join("\n", lines));
    }

    // ------------------------------------------------------------------ ngày, giờ

    private static final Pattern VIETNAM = Pattern.compile("viet nam|vn|ha noi|sai gon|tp ?hcm|hcm|(?:thanh pho |tp )?ho chi minh|da nang|hue|hai phong|can tho|da lat|nha trang|vung tau|long an|quang ninh|ha long|phu quoc|day|do|minh|cho (?:minh|toi)|thanh pho(?: nay)?");
    private static final Map<String, String> ZONES = Map.ofEntries(Map.entry("nhat", "Asia/Tokyo"), Map.entry("nhat ban", "Asia/Tokyo"), Map.entry("tokyo", "Asia/Tokyo"),
            Map.entry("han quoc", "Asia/Seoul"), Map.entry("han", "Asia/Seoul"), Map.entry("seoul", "Asia/Seoul"), Map.entry("trung quoc", "Asia/Shanghai"), Map.entry("bac kinh", "Asia/Shanghai"),
            Map.entry("dai loan", "Asia/Taipei"), Map.entry("singapore", "Asia/Singapore"), Map.entry("thai lan", "Asia/Bangkok"), Map.entry("an do", "Asia/Kolkata"), Map.entry("dubai", "Asia/Dubai"),
            Map.entry("anh", "Europe/London"), Map.entry("london", "Europe/London"), Map.entry("luan don", "Europe/London"), Map.entry("phap", "Europe/Paris"), Map.entry("paris", "Europe/Paris"),
            Map.entry("duc", "Europe/Berlin"), Map.entry("berlin", "Europe/Berlin"), Map.entry("nga", "Europe/Moscow"), Map.entry("moscow", "Europe/Moscow"),
            Map.entry("new york", "America/New_York"), Map.entry("los angeles", "America/Los_Angeles"), Map.entry("california", "America/Los_Angeles"),
            Map.entry("sydney", "Australia/Sydney"), Map.entry("melbourne", "Australia/Melbourne"));

    /** Trả lời câu hỏi giờ, thứ, ngày dương, ngày âm. Null nếu câu không hỏi những thứ này. */
    private static String clockQuestion(String f, LocalDateTime now, AppUser user) {
        String q = f.replaceFirst("^(?:(?:nay|bot|ban oi|bot oi|cho (?:minh|toi)(?: biet| hoi)?|lam on|vui long|hay|ban co the|ban co biet|co biet|noi)[, ]+)+", "").replaceFirst("(?: (?:vay|the|nhi|roi|a|khong|dung khong))+$", "").strip();
        var time = Pattern.compile("^(?:(?:bay gio|gio|hien tai|thoi gian|hien gio|gio hien tai|thoi gian hien tai) )*(?:la |dang la )?may gio(?: (?:o|tai|ben) (.+?))?$|^(?:(?:bay gio|gio|hien tai|thoi gian(?: hien tai)?|hien gio) )*(?:o|tai|ben) (.+?) (?:(?:bay gio|dang|la|hien tai) )*may gio$|^(?:gio|thoi gian)(?: hien tai)?(?: (?:o|tai|ben) (.+?))?(?: (?:bay gio|la gi|la bao nhieu))*$").matcher(q);
        if (time.matches() && !q.equals("gio") && !q.equals("thoi gian")) {
            String place = time.group(1) != null ? time.group(1) : time.group(2) != null ? time.group(2) : time.group(3);
            if (place == null || VIETNAM.matcher(place).matches()) return "Bây giờ là " + VnFormat.time(now.toLocalTime()) + (place == null ? "." : " giờ Việt Nam.");
            String zone = ZONES.get(place);
            if (zone == null) return "Mình chưa biết giờ ở nơi này. Ở Việt Nam đang là " + VnFormat.time(now.toLocalTime()) + ".";
            var there = now.atZone(user.zone()).withZoneSameInstant(ZoneId.of(zone));
            return "Ở đó đang là " + VnFormat.time(there.toLocalTime()) + ", " + VnFormat.dayName(there.getDayOfWeek()) + " " + DAY.format(there) + ".";
        }
        LocalDate today = now.toLocalDate();
        if (q.matches("(?:(?:hom nay|nay|bua nay)(?: la)? )?(?:ngay |mung |bao nhieu |may )*am lich(?: hom nay)?(?: la)?(?: ngay)?(?: may| bao nhieu| nao)?|(?:hom nay|nay)(?: la)?(?: ngay| mung)? (?:may|bao nhieu) am(?: lich)?|(?:hom nay|nay) am(?: lich)?(?: la)? (?:ngay |mung )?(?:may|bao nhieu)")) {
            var moon = LunarCalendar.fromSolar(today);
            return "Hôm nay " + DAY.format(today) + " là " + (moon.day() <= 10 ? "mùng " : "ngày ") + moon.day() + " tháng " + (moon.month() == 1 ? "Giêng" : moon.month() == 12 ? "Chạp" : moon.month()) + (moon.leap() ? " nhuận" : "") + " âm lịch.";
        }
        if (q.matches("(?:hom nay|nay|bua nay)(?: la)?(?: ngay| thu| thang)+(?: may| bao nhieu| nao| gi)(?: thang may| thu may| roi)*|(?:hom nay )?ngay may thang may|(?:hom nay|nay)(?: la)? thu may ngay may|(?:hom nay |nay )?(?:thu may|ngay may|thang may)"))
            return "Hôm nay là " + VnFormat.dayName(now.getDayOfWeek()) + ", " + DAY.format(now) + ".";
        // "ngày 15/8 là thứ mấy", "còn bao nhiêu ngày nữa tới Tết"
        var which = Pattern.compile("^(.+?) (?:la |roi vao |vao )*(?:thu may|ngay nao(?: trong tuan)?|ngay thu may|ngay bao nhieu|ngay may)$").matcher(q);
        if (which.matches()) {
            LocalDate day = named(which.group(1), today);
            if (day != null) return VnFormat.dayName(day.getDayOfWeek()) + ", " + DAY.format(day) + ".";
        }
        var left = Pattern.compile("^(?:con )?(?:bao nhieu|may) (?:ngay|hom)(?: nua)?(?: la| thi)*(?: den| toi) (.+)$|^(?:con )?bao lau(?: nua)?(?: la| thi)*(?: den| toi) (.+)$").matcher(q);
        if (left.matches()) {
            LocalDate day = named(left.group(1) != null ? left.group(1) : left.group(2), today);
            if (day != null) return "Còn " + java.time.temporal.ChronoUnit.DAYS.between(today, day) + " ngày nữa, vào " + VnFormat.dayName(day.getDayOfWeek()) + " " + DAY.format(day) + ".";
        }
        return null;
    }

    private static LocalDate named(String phrase, LocalDate today) {
        if (phrase.matches("tet(?: am| nguyen dan| am lich)?|mung (?:1|mot) tet")) return LunarCalendar.onOrAfter(1, 1, today);
        if (phrase.matches("trung thu|tet trung thu")) return LunarCalendar.onOrAfter(15, 8, today);
        if (phrase.matches("ram(?: thang nay| nay| toi)?")) return LunarCalendar.onOrAfter(15, 0, today);
        String date = phrase.matches("noel|giang sinh") ? "25/12" : phrase.matches("tet (?:tay|duong|duong lich)") ? "1/1" : phrase.matches("quoc khanh") ? "2/9" : phrase;
        if (!date.matches("(?:ngay )?\\d{1,2}(?:(?:/| thang )\\d{1,2}(?:(?:/| nam )\\d{4})?)?(?: thang nay)?")) {
            var wd = Pattern.compile("(?:ngay )?(?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|(chu nhat))(?: (tuan (?:sau|toi)|tuan nay|toi|nay))?").matcher(phrase);
            if (!wd.matches()) return null;
            int d = wd.group(2) != null ? 7 : weekday(wd.group(1));
            return wd.group(3) != null && wd.group(3).matches("tuan (?:sau|toi)") ? today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(d - 1)
                    : today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        }
        return onDate(date.matches("\\d{1,2}") ? "ngay " + date : date, today);
    }

    // ------------------------------------------------------------------ bước cuối: khi không bộ nào hiểu

    Step late(UserContext ctx, String raw) {
        AppUser user = ctx.user();
        long account = ctx.account().getId();
        String s = TAIL.matcher(HEAD.matcher(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "")).replaceFirst("")).replaceFirst("").strip();
        String f = ChatLanguage.fold(s), low = TextNormalizer.lower(s);
        var now = time.nowIn(user.zone());
        if (s.isEmpty()) return Step.NONE;
        // Tính nhanh, ngày giờ
        var math = Pattern.compile("^(\\d{1,9}(?:[.,]\\d+)?) ?(\\+|cong|-|tru|x|\\*|nhan|/|:|chia) ?(\\d{1,9}(?:[.,]\\d+)?)(?: (?:bang|la) (?:may|bao nhieu)| =)?$").matcher(f);
        if (math.matches()) {
            var a = new java.math.BigDecimal(math.group(1).replace(',', '.'));
            var b = new java.math.BigDecimal(math.group(3).replace(',', '.'));
            if (math.group(2).matches("/|:|chia") && b.signum() == 0) return Step.say("Không chia được cho 0.");
            var r = switch (math.group(2)) { case "+", "cong" -> a.add(b); case "-", "tru" -> a.subtract(b); case "/", ":", "chia" -> a.divide(b, 4, java.math.RoundingMode.HALF_UP); default -> a.multiply(b); };
            return Step.say("= " + r.stripTrailingZeros().toPlainString().replace('.', ','));
        }
        var clock = clockQuestion(f, now, user);
        if (clock != null) return Step.say(clock);
        if (f.matches("xong|xong roi|xong het roi|xong viec roi")) {
            var recent = recent(account);
            var owed = spending.balances(user.getId());
            var item = "D".equals(recent.last()) && recent.reminder() != null ? reminders.upcoming(user.getId()).stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null) : null;
            if (item != null && !owed.isEmpty()) {
                var debt = spending.lastBalance(user.getId(), account).orElse(owed.getFirst());
                return Step.say("Bạn xong việc nào?\n• “" + item.getContent() + "” " + VnFormat.when(at(item, user), now.toLocalDate()) + ": nhắn “hủy lịch " + item.getContent().toLowerCase(Locale.ROOT)
                        + "” để khỏi nhắc nữa\n• " + (debt.receivable() ? debt.name() + " nợ bạn " + money(debt.amount()) + ": nhắn “" + debt.name() + " trả hết rồi”"
                        : "Bạn nợ " + debt.name() + " " + money(debt.amount()) + ": nhắn “đã trả hết nợ " + debt.name() + "”") + "\nChưa đổi gì.");
            }
        }
        if (f.matches("(?:ok|oke|okie|oki|u|uh|um|xong|xong roi|xong het roi|xong viec roi|duoc roi|da|vang|ro roi)")) return Step.say("👍");
        if (f.matches("(?:dong y|xac nhan|huy|huy di|thoi|thoi huy|khong|khong phai|bo qua|dung roi|dung)"))
            return Step.say("Hiện không có gì đang chờ bạn xác nhận hay hủy, mình chưa đổi gì. Muốn bỏ khoản vừa ghi, nhắn “xóa khoản vừa rồi”. Muốn bỏ một lịch, nhắn “hủy lịch” kèm tên.");
        // Trò chuyện
        if (f.matches("(?:ok |oke |da |vang )?(?:cam on|thanks?|thank you|tks|cam ta).*")) return Step.say("Không có gì đâu 😊 Cần nhắc việc hay ghi chi tiêu thì cứ nhắn mình.");
        if (f.matches("(?:xin )?chao(?: .*)?|hello.*|hi|alo|chuc (?:buoi sang|ngu ngon|ngay moi).*")) return Step.say("Chào bạn 👋 Hôm nay cần mình nhắc việc gì không?");
        if (f.matches("(?:tam biet|bye.*|hen gap lai.*|di ngu day.*|ngu ngon.*)")) return Step.say("Tạm biệt bạn nhé 👋");
        if (f.matches("(?:ban|bot|may) (?:la ai|ten gi|ten la gi|la gi)|ai tao ra ban.*")) return Step.say("Mình là bot nhắc việc và ghi chép cá nhân. Mình nhắc lịch, ghi thu chi, sổ nợ, ghi chú và gửi bản tin sáng. Nhắn /help để xem ví dụ.");
        if (f.matches("(?:ban|bot|may) (?:lam|giup) duoc (?:nhung )?gi.*|(?:ban|bot) co (?:nhung )?(?:tinh nang|chuc nang) gi.*|huong dan(?: su dung)?.*|dung (?:bot|ban) (?:the nao|sao).*"))
            return Step.say("Mình giúp được:\n• Nhắc việc: “nhắc mình mai 8h họp”\n• Thu chi: “ăn trưa 50k”, “tháng này tiêu bao nhiêu”\n• Nợ: “cho Nam mượn 300k”\n• Ghi chú: “lưu mã cửa 1234”\n• Thời tiết, tin tức: “mai có mưa không”\nNhắn /help để xem đầy đủ.");
        if (f.matches(".*\\b(?:lam sao|mang rang|man rang|cach|the nao|lam the nao)\\b.*\\b(?:luu|ghi)(?: lai)? ghi chu\\b.*|(?:lam sao|mang rang|man rang|cach) (?:de )?(?:ghi|luu)\\b.*"))
            return Step.say("Bạn nhắn “ghi: nội dung cần lưu” hoặc “lưu lại …”. Muốn tìm lại, cứ hỏi tự nhiên, ví dụ “xe mình để đâu?”.");
        if (f.matches("(?:ke|noi) (?:chuyen|cau) (?:cuoi|vui|hai)(?: di| nghe)*|(?:lam|chon) (?:minh|toi) cuoi.*"))
            return Step.say("Vì sao cuốn lịch hay lo lắng? Vì ngày của nó đã được đếm sẵn 😄");
        if (low.matches("(?U)(?:hôm nay |mình |tôi |tui |nay )*(?:buồn|chán|mệt|stress|áp lực|nản|cô đơn|khó chịu|đói|buồn ngủ)(?: (?:quá|ghê|thế|vl|lắm|rồi|muốn chết|thật).*)?|.*\\b(?:mệt|buồn|chán|đói) (?:ghê|quá|thế|vl|mỏi)$"))
            return Step.say("Nghe có vẻ hôm nay không dễ dàng. Bạn nghỉ một chút nhé. Nếu muốn, mình nhắc bạn giải lao, ví dụ “nhắc mình 15 phút nữa đi dạo”.");
        if (f.matches("(?:bat|tat|mo|dong|chinh|tang|giam) (?:den|dieu hoa|may lanh|tivi|quat|nhac|loa|cua|am luong|bai hat)(?: .*)?|(?!.*\\b(?:\\d{1,2}(?:h|g|:| gio)\\d{0,2}|mai|toi nay|chieu nay|sang nay|trua nay)\\b)(?:goi|nhan tin|gui mail|gui email|dat xe|dat do an) .*"))
            return Step.say("Việc này mình chưa làm được. Mình nhắc việc, ghi thu chi, sổ nợ, ghi chú, xem thời tiết và tin mới được. Nhắn /help để xem ví dụ.");
        // Điều vừa kể về mình hoặc người thân, không có từ "lưu"
        boolean asks = raw.strip().endsWith("?") || f.matches(".*\\b(?:gi|nao|dau|may|ai|bao nhieu|khong|chua|the nao)$|.*\\b(?:gi|nao|khi nao|o dau|bao nhieu)\\b.*");
        if (asks) {
            var m = Pattern.compile("^(.+?) (?:khong an duoc|kieng(?: an)?|di ung)(?: (?:cai )?gi| nhung gi)(?: ay)?$").matcher(f);
            if (m.matches()) return Step.as("/tim " + (m.group(1).matches("minh|toi|tui|em|t") ? "" : s.substring(0, m.end(1)) + " ") + "dị ứng");
            m = Pattern.compile("^(.+?) thich (?:an |uong |mau )?(?:gi|mau gi|nhung gi)(?: ay)?$").matcher(f);
            if (m.matches()) return Step.as("/tim " + s.substring(0, m.end(1)) + " thích");
            m = Pattern.compile("^(.+?) (hoc|lam|o) (?:o )?(lop|truong|cong ty|dau|phong)(?: nao| gi)?$").matcher(f);
            if (m.matches()) return Step.as("/tim " + s.substring(0, m.end(2)));
            return Step.NONE;
        }
        String subject = "(?:(?:vợ|chồng|con|con trai|con gái|mẹ|bố|ba|má|em|anh|chị|bé|ông|bà|người yêu|bạn trai|bạn gái)(?: (?:mình|tôi|tui|em|trai|gái))?(?: \\p{L}+)?|mình|tôi|tui|\\p{Lu}\\p{L}+)";
        var about = Pattern.compile("(?U)^" + subject + " (?:bị )?(?:dị ứng|(?:thích|ghét|sợ)(?!.*\\b(?:này|đó|nó|kia)\\b)|học (?:lớp|trường)|làm (?:ở|tại|việc)|đi giày|mặc size|cao|nặng|tên|sinh (?:ngày|năm)) .+");
        // "Con gái tên Bống": chữ đầu câu viết hoa vẫn là từ chỉ người thân
        if (about.matcher(s).matches() || about.matcher(s.substring(0, 1).toLowerCase(Locale.ROOT) + s.substring(1)).matches()
                || low.matches("(?U)^(?:.{2,30}) (?:gửi|để|cất|treo|đựng|cho mượn) (?:ở|tại|trong|dưới|trên|bên) .+") && !f.matches(".*\\b(?:mai|hom nay|nhac|\\d+h\\d*)\\b.*")
                || low.matches("(?U)^bé \\p{L}+ (?:cao|nặng) .+"))
            return Step.as("ghi: " + s);
        return Step.NONE;
    }
}
