package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.dto.TalkTopic;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.service.FollowUpService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.utils.ClauseSplitter;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Hiểu câu nói tiếp: "à 9h cơ", "cái kia hủy đi", "nó trả 200k rồi", "còn hôm qua?".
 * Cách làm: tách giá trị (giờ, ngày, số tiền) ra khỏi câu, bỏ các từ đệm, rồi xem phần còn lại.
 * Không còn gì thì câu nói về mục vừa nhắc tới. Còn tên của đúng một mục thì nói về mục đó. Còn chữ khác thì không phải
 * câu nói tiếp, để nguyên cho các bộ xử lý phía sau. Nhờ vậy "hàng xóm bảo 60k cơ" không sửa nhầm khoản vừa ghi.
 */
@Service
public class FollowUpServiceImpl implements FollowUpService {
    private static final String F = "(?iuU)";

    private final ReminderPhraseTranslator reminderPhraseTranslator;
    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ConversationMemoryService conversationMemoryService;
    private final ChoicePromptService choicePromptService;
    private final AgendaPhraseTranslator agendaPhraseTranslator;
    private final ExpenseConversationService spending;
    private final ReminderService reminders;
    private final VietnameseTimeParser parser;
    private final ItemEditService edits;
    private final PersonalItemConversationService organizer;
    private final ReminderDraftService plans;

    public FollowUpServiceImpl(ReminderPhraseTranslator reminderPhraseTranslator, MoneyPhraseTranslator moneyPhraseTranslator, ConversationMemoryService conversationMemoryService, ChoicePromptService choicePromptService, AgendaPhraseTranslator agendaPhraseTranslator, ExpenseConversationService spending, ReminderService reminders,
                    VietnameseTimeParser parser, ItemEditService edits, PersonalItemConversationService organizer, ReminderDraftService plans) {
        this.reminderPhraseTranslator = reminderPhraseTranslator;
        this.moneyPhraseTranslator = moneyPhraseTranslator;
        this.conversationMemoryService = conversationMemoryService;
        this.choicePromptService = choicePromptService;
        this.agendaPhraseTranslator = agendaPhraseTranslator;
        this.spending = spending;
        this.reminders = reminders;
        this.parser = parser;
        this.edits = edits;
        this.organizer = organizer;
        this.plans = plans;
    }

    // ------------------------------------------------------------------ từ đệm

    public record Words(Set<String> exact, Set<String> folded) {
        public static Words of(String... lists) {
            var a = new HashSet<String>();
            for (String l : lists) a.addAll(List.of(l.strip().split("\\s+")));
            var b = new HashSet<String>();
            a.forEach(w -> b.add(TextNormalizer.fold(w)));
            return new Words(Set.copyOf(a), Set.copyOf(b));
        }
        public boolean has(String word, boolean plain) { return exact.contains(word) || plain && folded.contains(word); }
    }

    private static final String BASE = "à ạ á ơ ờ ừ ừm ưm uh ừa ok oke okie oki ơi thôi mà đi nhé nha nhá nhen nghen nghe hen hỉ hè hí hề ha ik ie nka nhoa nhỉ bạn b bot má vs với dùm giùm giúp hộ cho mình tôi tui t tớ mk luôn lun "
            + "cơ chứ lận đấy đó vậy nữa nx lại thì là mới ms đúng trúng hơn cái vừa này kia nãy hồi nhầm lộn sai quên ý hẳn xíu tí chút còn và";
    private static final String CHANGE = "để lấy chốt đổi dời chuyển sửa chỉnh set update cập nhật nhích đẩy hoãn lùi lui đặt thành sang qua qa tới đến về lên xuống kéo tính lệnh ghi";
    private static final Words TIME_FILL = Words.of(BASE, CHANGE, "vào lúc giờ lịch cùng cũ vẫn hẹn buổi ngày hôm hộ nhắc báo");
    private static final Words SHIFT_FILL = Words.of(BASE, CHANGE, "vào lịch giờ trễ muộn sớm chậm nới thêm cộng sau trước");
    private static final Words MONEY_FILL = Words.of(BASE, CHANGE, "khoản tiền số hết tổng gõ chính xác thực ra hóa hoá tăng giảm nâng hạ hóa đơn món cả rồi giá chỉ có");
    private static final Words DAY_FILL = Words.of(BASE, CHANGE, "khoản của vào ngày mua chi nhận từ hôm tiền rồi được");
    private static final Words DROP = Words.of(BASE, "hủy huỷ xóa xoá bỏ khỏi đừng gỡ dẹp tắt dừng ngưng không khong ko k hông hem cần lịch nhắc nhở lời kèo note ghi chú lưu khoản sổ ra lặp báo thức đâu giao dịch tính thừa trùng bị rồi đặt giữ");

    private static boolean plain(String s) {
        String low = TextNormalizer.lower(s);
        return low.equals(TextNormalizer.fold(low));
    }

    /** Các từ còn lại sau khi bỏ từ đệm, giữ nguyên thứ tự. */
    private static List<String> left(String text, Words fill, boolean plain) {
        var out = new ArrayList<String>();
        for (String w : TextNormalizer.lower(text).replaceAll("\\bvừa rồi\\b|\\bvua roi\\b", "vừa").replaceAll("lúc nãy|luc nay|hồi nãy|hoi nay", " ").split("[^\\p{L}\\d/#:]+")) {
            if (w.isEmpty() || fill.has(w, plain)) continue;
            out.add(w);
        }
        return out;
    }

    private static final Pattern QUESTION_TAIL = Pattern.compile(F + "[, ]+(?:được|đc|dc|duoc) (?:không|ko|k|khong|hông|chưa)$|[, ]+(?:là được|cũng được|la duoc)$");
    private static final Pattern NOT_THIS = Pattern.compile(F + "^(?:à |ừ |thôi )?(?:không|khong) phải (?!của|là của)([^,]+?)(?:,| mà là| mà| đâu,?) (.+)$");
    private static final Pattern NOT_THAT = Pattern.compile(F + "^(.+?),? (?:chứ |nha |nhé |cơ )?(?:không|khong) phải (?!của|chi|thu)[^,]+$");
    private static final Pattern THEY_SAID = Pattern.compile(F + "^(?:(?:họ|bên kia|khách|bên đó|đối tác) (?:báo|hẹn|đổi|dời|chuyển)(?: lại)?(?: lịch| giờ)?|nhìn lại (?:hóa đơn|bill)(?: thì)?|xem lại(?: thì)?|tính lại(?: thì| rồi)?) (?=.*\\d|thứ |mai|mốt|tuần|chủ nhật)");
    private static final Pattern REASON = Pattern.compile(".*\\b(?:ban|(?:som|tre|muon)(?: qua| xiu| ti| chut)?|sai|nham|lon|quen|ho|ben kia|khach|bao lai|doi gio|doi y|khong kip|khong phai|keo|tinh lai|nhin lai|it qua|nhieu qua|thua|met|tu tu|khoan|chua|khong mua|tra lai|nguoi khac|tu nho|khong di|khong hop|ve roi|xong|trung|huy)\\b.*");

    /** Bỏ phần rào đón: "8h sớm quá, 9h đi" → "9h đi"; "không phải 50k, 60k" → "60k". */
    public static String core(String s) {
        String t = QUESTION_TAIL.matcher(s.strip()).replaceFirst("").replaceFirst(F + "^(?:à |ờ |ừ )?(?:không phải,|(?:không|nhầm|sai|lộn|quên)[, ]) *(?=\\d)", "").strip();
        for (int i = 0; i < 3; i++) {
            String before = t;
            var not = NOT_THIS.matcher(t);
            if (not.matches()) t = not.group(2).strip();
            not = NOT_THAT.matcher(t);
            if (not.matches()) t = not.group(1).strip();
            t = THEY_SAID.matcher(t).replaceFirst("").strip();
            int cut = t.lastIndexOf(", ");
            if (cut > 0) {
                String first = t.substring(0, cut);
                if (REASON.matcher(ChatLanguage.fold(first)).matches() || left(first, TIME_FILL, plain(t)).isEmpty()) t = t.substring(cut + 2).strip();
            }
            if (t.equals(before)) break;
        }
        return t;
    }

    // ------------------------------------------------------------------ giờ và ngày

    private static final String PART = "(?:sáng|trưa|chiều|tối|đêm)";
    private static final Pattern TIMEY = Pattern.compile(F + "(?<![\\p{L}\\d/.,#])(?:"
            + "\\d{1,2}(?:[hg:]\\d{2}|[hg])(?: (?:" + PART + "|sang|trua|chieu|toi|dem)(?![\\p{L}]))?|\\d{1,2} (?:giờ|gio)(?: \\d{1,2}(?: ?(?:phút|phut))?)?(?: (?:rưỡi|ruoi))?(?: (?:" + PART + "|sang|trua|chieu|toi|dem)(?![\\p{L}]))?|\\d{1,2} (?:rưỡi|ruoi)(?: " + PART + ")?"
            + "|(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)(?: (?:tuần|tuan) (?:sau|tới|toi|này|nay))?|t[2-7]|chủ nhật|chu nhat|cn"
            + "|(?:" + PART + " )?(?:ngày mai|ngay mai|ngày kia|ngay kia|ngày mốt|ngay mot|mai|mốt|hôm nay|hom nay)|" + PART + " nay"
            + "|(?:ngày |ngay )?\\d{1,2}/\\d{1,2}(?:/\\d{4})?|(?:ngày|ngay) \\d{1,2}(?: (?:tháng|thang) \\d{1,2})?|\\d{1,2} (?:tháng|thang) \\d{1,2}"
            + "|(?:cuối|cuoi) (?:tuần|tuan)|(?:đầu |dau )?(?:tuần|tuan) (?:sau|tới|toi)|(?:buổi )?" + PART + ")(?![\\p{L}\\d])");
    private static final Pattern CLOCK = Pattern.compile(F + "\\d{1,2}(?:[hg:]| ?giờ| ?gio| rưỡi| ruoi)");
    private static final Pattern DATE = Pattern.compile(F + "(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|\\bt[2-7]\\b|chủ nhật|chu nhat|\\bcn\\b|mai|mốt|kia|\\bnay\\b|\\d/\\d|ngày \\d|ngay \\d|tháng|thang|tuần|tuan");
    private static final Pattern PAST = Pattern.compile("(?U).*\\b(?:hôm qua|hôm trước|hôm kia|tối qua|sáng qua|chiều qua|bữa trước|bình thường|hồi trước|mọi khi|trước đây|hom qua|hom truoc)\\b.*");
    private static final Pattern DURATION = Pattern.compile(F + "(?<![\\p{L}\\d])(?:(nửa|nua|một|mot|\\d{1,3}) ?(tiếng|tieng|giờ|gio|phút|phut|ph|p|ngày|ngay|tuần|tuan)(?: (rưỡi|ruoi))?|(tiếng|tieng)(?= (?:nữa|nua|sau)))(?![\\p{L}\\d])");

    private record Timed(String phrase, String rest) {
        boolean clock() { return CLOCK.matcher(phrase).find(); }
        boolean date() { return DATE.matcher(phrase).find(); }
    }

    private static Timed timed(String n) {
        var m = TIMEY.matcher(n);
        var phrase = new StringJoiner(" ");
        var rest = new StringBuilder();
        int end = 0;
        while (m.find()) {
            phrase.add(m.group());
            rest.append(n, end, m.start()).append(' ');
            end = m.end();
        }
        return end == 0 ? null : new Timed(phrase.toString(), rest.append(n.substring(end)).toString());
    }

    /** Cụm giờ, ngày nếu ngoài nó câu chỉ còn từ đệm. Null nếu câu còn ý khác. */
    public static String onlyTime(String raw, LocalDate today) {
        String s = core(raw), n = TimeWords.normalize(s, today);
        var t = timed(n);
        return t != null && left(t.rest(), Words.of(BASE, CHANGE, "vào lúc giờ nhắc khoảng tầm chắc nhớ hẹn đặt ngày"), plain(s)).isEmpty() ? t.phrase() : null;
    }

    private record Span(long minutes, String rest, boolean hours) {}

    private static Span span(String n) {
        var m = DURATION.matcher(n);
        if (!m.find()) return null;
        String rest = n.substring(0, m.start()) + " " + n.substring(m.end());
        if (m.group(4) != null) return new Span(60, rest, false);
        String unit = TextNormalizer.fold(TextNormalizer.lower(m.group(2))), count = TextNormalizer.fold(TextNormalizer.lower(m.group(1)));
        double k = count.equals("nua") ? .5 : count.equals("mot") ? 1 : Integer.parseInt(count);
        if (m.group(3) != null) k += .5;
        return new Span(Math.round(k * (unit.startsWith("p") ? 1 : unit.startsWith("ngay") ? 1440 : unit.startsWith("tuan") ? 10080 : 60)), rest, unit.equals("gio") && !count.equals("nua"));
    }

    // ------------------------------------------------------------------ cửa vào

    @Override
    public PhraseStep apply(UserContext ctx, long account, String raw, String f, LocalDateTime now, boolean question) {
        var user = ctx.user();
        long uid = user.getId();
        var recent = conversationMemoryService.recent(account);
        var topic = conversationMemoryService.topic(account);
        boolean talking = topic != null;
        String s = core(raw), g = ChatLanguage.fold(s);
        if (s.isEmpty() || s.length() > 90 || plans.pending(account)) return null;

        // Lựa chọn khi nhiều lời nhắc tới cùng lúc: "lịch #12: xong rồi"
        var about = Pattern.compile("(?s)^lịch #(\\d{1,18}): (.+)$").matcher(raw);
        if (about.matches()) {
            String said = about.group(2);
            return fired(user, account, new RecentItem(Long.valueOf(about.group(1)), recent.entry(), recent.note(), "F", recent.at()), core(said), ChatLanguage.fold(core(said)), ChatLanguage.fold(said), now, true);
        }
        PhraseStep step = draft(uid, account, s, g, f);
        if (step == null) step = book(uid, account, s, g, raw);
        if (step == null) step = pendingMoney(uid, account, g, f);
        if (step == null && talking && spending.pendingAction(uid, account) == null) step = topic(user, account, topic, s, g, now);
        if (step == null && !talking && "F".equals(recent.last())) step = fired(user, account, recent, s, g, f, now, false);
        if (step == null) step = reminder(ctx, account, recent, s, g, raw, now, talking);
        if (step == null && !question) step = debt(uid, account, recent, s, g, now);
        if (step == null && !raw.matches("\\s*[+-].*")) step = money(uid, account, recent, s, g, raw, now.toLocalDate(), talking);
        if (step == null) step = note(user, account, recent, s, g, f);
        return step;
    }

    // ------------------------------------------------------------------ bản nháp nhiều khoản

    private static final Words YES = Words.of(BASE, "lưu ghi đúng chuẩn chốt duyệt yes hết cả hai 2 vào sổ đr okla xác nhận đồng ý vâng dạ rồi được chính xác");
    private static final Pattern YES_WORD = Pattern.compile("(?:.*\\b)?(?:luu|ghi|dung|chuan|chot|duyet|yes|dr|okla|ok|oke|okie|oki|xac nhan|dong y|vang|da|u|uh|um)\\b.*");
    private static final Pattern NO_WORD = Pattern.compile(".*\\b(?:khong|ko|k|dung (?:luu|ghi)|khoi|thoi|huy|bo|sai|chua)\\b.*");

    private PhraseStep draft(long uid, long account, String s, String g, String f) {
        var lines = spending.draft(uid, account);
        if (lines.isEmpty()) return null;
        boolean plain = plain(s);
        String spoken = spokenMoney(s), m = ChatLanguage.fold(spoken);
        var amount = Pattern.compile(EverydayText.AMT).matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            int row = row(lines, rest, plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, spending.value(value)));
            String label = String.join(" ", left(rest, Words.of(BASE, "thêm quên cả cộng món khoản"), plain));
            if (Pattern.compile("(?:^|.* )(?:them|quen|con|nua|ca|cong)(?: .*|$)").matcher(m).matches() && !label.isEmpty() && label.split(" ").length <= 5)
                return new PhraseStep(null, spending.addToDraft(uid, account, label, spending.value(value)));
            return null;
        }
        var bare = Pattern.compile("^(.+?) (\\d{1,3})(?: .*)?$").matcher(g);
        if (bare.matches() && row(lines, bare.group(1), plain) >= 0 && left(s.substring(bare.end(2)), Words.of(BASE), plain).isEmpty())
            return new PhraseStep(null, spending.editDraft(uid, account, row(lines, bare.group(1), plain), Long.parseLong(bare.group(2)) * 1000));
        if (g.matches(".*\\b(?:bo|xoa|khong co|khoi|tru)\\b.+")) {
            int row = row(lines, s.replaceAll(F + "\\b(?:bỏ|xóa|xoá|không có|khỏi|trừ|bo|xoa|khong co|ra|đi)\\b", " "), plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, 0));
        }
        if (YES_WORD.matcher(g).matches() && !NO_WORD.matcher(f).matches() && left(s, YES, plain).isEmpty()) return approve(uid, account);
        if (NO_WORD.matcher(f).matches() && left(s, Words.of(BASE, "lưu ghi hủy huỷ không ko k khỏi đừng bỏ xóa xoá sai rồi nữa"), plain).isEmpty()) return PhraseStep.as("hủy");
        return null;
    }

    private PhraseStep approve(long uid, long account) {
        var saved = spending.approveBatch(uid, account);
        if (saved.isEmpty()) return null;
        conversationMemoryService.touchedBatch(uid, account, saved.get());
        return PhraseStep.say(saved.get());
    }

    /** Dòng của bản nháp mà cụm này nói tới, -1 nếu không rõ. */
    private static int row(List<ExpenseConversationService.EntryView> lines, String text, boolean plain) {
        String f = ChatLanguage.fold(text);
        var at = Pattern.compile("\\b(?:dong|cai|khoan|mon|so)(?: thu| so)? (\\d|dau tien|dau|nhat|hai|ba|bon|cuoi)\\b").matcher(f);
        if (at.find()) {
            int i = switch (at.group(1)) { case "dau tien", "dau", "nhat" -> 1; case "hai" -> 2; case "ba" -> 3; case "bon" -> 4; case "cuoi" -> lines.size(); default -> Integer.parseInt(at.group(1)); };
            return i >= 1 && i <= lines.size() ? i - 1 : -1;
        }
        String key = TextNormalizer.fold(String.join(" ", left(text, MONEY_FILL, plain)));
        if (key.isEmpty()) return -1;
        int hit = -1;
        for (int i = 0; i < lines.size(); i++) if ((" " + ChatLanguage.fold(lines.get(i).label()) + " ").contains(" " + key + " ")) {
            if (hit >= 0) return -1;
            hit = i;
        }
        return hit;
    }

    // ------------------------------------------------------------------ dự án, thói quen đang mở

    private PhraseStep book(long uid, long account, String s, String g, String raw) {
        String[] open = organizer.focused(uid, account).split("\\|", 2);
        if (open.length < 2 || MoneyMention.has(g)) return null;
        if (open[0].equals("PROJECT")) {
            var tasks = organizer.taskTitles(uid, open[1]);
            if (g.matches("(?:con |co )?(?:nhung )?(?:viec )?(?:gi|nao)(?: nua| chua xong| khong)*|(?:gom|co)(?: nhung)?(?: viec)? (?:gi|nao)|co nhung viec gi|(?:toi|den|lam toi|lam den) dau(?: roi)?|(?:xem )?danh sach viec|tien do(?: the nao| sao)?(?: roi)?")) return PhraseStep.as("còn việc nào");
            var done = Pattern.compile("^(?:(?:da |vua |minh )*(?:lam )?(?:xong|hoan thanh) (.+?)|(.+?) (?:da )?(?:lam )?xong)(?: roi)?$").matcher(g);
            if (done.matches()) {
                String key = done.group(1) != null ? done.group(1) : done.group(2);
                for (int i = 0; i < tasks.size(); i++) if (ChatLanguage.fold(tasks.get(i)).equals(key)) return PhraseStep.as("việc " + (i + 1) + " xong");
            }
            String whole = raw.strip(), wf = ChatLanguage.fold(whole);
            var add = Pattern.compile("^(?:quen[, ]+|a )?(?:(?:them|bo sung)(?: ca| viec| cong viec| mot viec| viec la)*|con|them viec) (.+?)(?: nua| nhe| nha)*$").matcher(wf);
            if (add.matches() && !wf.matches(".*\\b(?:gi|nao|dau|bao nhieu|nhac|\\d+h\\d*)\\b.*") && add.group(1).split(" ").length <= 8) return PhraseStep.as("thêm việc " + whole.substring(add.start(1), add.end(1)));
        }
        if (open[0].equals("HABIT")) {
            String title = ChatLanguage.fold(open[1]);
            if (g.matches("(?:hom nay |nay )?(?:da )?(?:lam |tap |xong)(?:xong )?(?:roi)?|(?:hom nay|nay) (?:da )?(?:lam|xong|lam xong)(?: roi)?|danh dau(?: cho)?(?: hom nay| nay)?|(?:hom nay |nay |vua |da )*" + Pattern.quote(title) + "(?: xong)?(?: roi)?")) return PhraseStep.as("hôm nay đã " + open[1]);
            if (g.matches("(?:chuoi |duoc )?(?:bao nhieu|may) ngay(?: lien tiep)?(?: roi)?|chuoi (?:bao nhieu|may)(?: ngay)?(?: roi)?|duoc (?:bao lau|may hom)(?: roi)?")) return PhraseStep.as("thống kê thói quen");
        }
        return null;
    }

    // ------------------------------------------------------------------ bot đang hỏi thêm về tiền

    private PhraseStep pendingMoney(long uid, long account, String g, String f) {
        String action = spending.pendingAction(uid, account);
        if (action == null) {
            if (!spending.deletePending(account)) return null;
            if (f.matches("(?:nham[, ]+)?(?:thoi|khong|ko|k|khoan|khoan da|huy|dung)(?:[, ]+(?:xoa|giu lai|giu nguyen|de do|di|da|dung xoa|de lai|bo|cu de))*|(?:nham[, ]+)?(?:dung|khong|khoi) xoa(?: nua)?|giu lai(?: di)?|de do(?: di)?|thoi de do")) return PhraseStep.as("hủy");
            if (f.matches("(?:(?:u|uh|ok|oke|okie|dung roi|chac chan|dong y|vang|co|yes)[, ]*)*(?:xoa|bo|huy)(?: di| luon| luon di| no di| giup minh)*|chac chan(?: roi)?|(?:u|uh|ok|oke|okie|vang|yes|dung roi|dong y|co|xac nhan)")) return PhraseStep.as("xác nhận xóa khoản");
            return null;
        }
        if (action.equals("DIRECTION")) {
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:chi|tien ra|tra|tra cho ho|chi ra|minh tra|dua ho)(?: do| ra| nhe| nha| di| thoi)*")) return PhraseStep.as("chi");
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:thu|tien vao|nhan|nhan duoc|duoc nhan|ho dua(?: minh)?|thu vao)(?: do| vao| nhe| nha| di| thoi)*")) return PhraseStep.as("thu");
        }
        if (action.equals("UNIT")) {
            if (f.matches("(?:la )?(?:k|nghin|ngan|ka|canh)(?: nhe| nha| dong| do| chu)*")) return PhraseStep.as("k");
            var exact = Pattern.compile("^(?:la |a )?(\\d[\\d.,]* ?(?:k|nghin|ngan|tr|trieu|d|dong))(?: nhe| nha| chu)*$").matcher(f);
            if (exact.matches()) return PhraseStep.as(spending.pendingText(uid, account) + " " + exact.group(1).replaceAll("\\s+", ""));
        }
        return null;
    }

    // ------------------------------------------------------------------ bot vừa nhắc xong

    private static final Words DONE = Words.of("ok oke okie ừ uh vâng dạ rồi mình tôi vừa mới đánh dấu đã cho hết xong xuôi làm hoàn thành done lâu đó nhé nha đấy à uống gọi tắt ăn đi tưới nộp mua việc này");

    private PhraseStep fired(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen) {
        var found = reminders.any(user.getId(), recent.reminder());
        if (found.isEmpty()) return null;
        var item = found.get();
        boolean plain = plain(s);
        if (f.matches("(?:u |uh |ok |oke )?(?:biet roi|nho roi|cam on.*|ok|oke|okie|u|uh|vang|da)")) return PhraseStep.say("👍");
        // Đúng việc vừa nhắc thì hiểu là đã làm: "uống rồi" sau "uống thuốc"
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (f.matches(".*\\b(?:xong|roi|done|hoan thanh|da lam)\\b.*") && !f.matches(".*\\b(?:chua|khong|nua|lai|mai|sao)\\b.*")
                && (left(f, DONE, true).isEmpty() || f.matches("(?:da |vua |moi )?" + Pattern.quote(first) + "(?: xong)?(?: roi)?(?: nhe| nha)?"))) {
            var which = which(user, account, item, chosen, f);
            if (which != null) return which;
            reminders.act(user, item.getId(), ReminderService.Action.DONE);
            conversationMemoryService.answered(account, item.getId());
            if (conversationMemoryService.fired(account).isEmpty()) conversationMemoryService.touchedReminder(account, item.getId());
            return PhraseStep.say("✅ Đã đánh dấu xong: " + item.getContent() + (item.isRecurring() ? "\n🔁 Lần tới: " + VnFormat.when(EverydayText.at(item, user), now.toLocalDate()) : ""));
        }
        String n = TimeWords.normalize(s, now.toLocalDate());
        var wait = Words.of(BASE, CHANGE, "nhắc tiếp sau hoãn đợi chờ snooze khoan từ lát chưa làm bận đang xong tẹo giờ nay cùng vào lúc báo gọi kêu nhở");
        var span = span(n);
        LocalDateTime at = null;
        if (span != null && left(span.rest(), wait, plain).isEmpty()) at = now.plusMinutes(span.minutes());
        var timed = at == null ? timed(n) : null;
        if (timed != null && left(timed.rest(), wait, plain).isEmpty() && !f.matches(".*\\b(?:nghi|khoi|khong can)\\b.*")) {
            var parsed = parser.parse("nhắc " + timed.phrase(), now);
            if (parsed.ok() && parsed.recurrence() == null)
                at = timed.clock() || !timed.date() ? parsed.eventAt() : parsed.eventAt().toLocalDate().atTime(PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.eventTime(item, user));
        }
        if (at == null && f.matches(".*\\b(?:lat|ti|chut|teo|sau)\\b.*") && f.matches(".*\\b(?:nua|nhac|sau)\\b.*") && left(s, wait, plain).isEmpty()) at = now.plusMinutes(10);
        if (at != null) {
            if (!at.isAfter(now)) return PhraseStep.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.");
            var which = which(user, account, item, chosen, f);
            if (which != null) return which;
            var moved = reminders.postpone(user, item.getId(), at.withSecond(0).withNano(0));
            if (moved.isEmpty()) return null;
            conversationMemoryService.answered(account, item.getId());
            conversationMemoryService.touchedReminder(account, moved.get().getId());
            return PhraseStep.say("⏰ Sẽ nhắc lại: " + moved.get().getContent() + "\n" + VnFormat.when(at.withSecond(0).withNano(0), now.toLocalDate()));
        }
        if (f.matches("(?:van )?(?:chua|chua (?:xong|lam|duoc|lam duoc|kip|lam kip|lam xong))(?: nua| dau| a| nhe)*"))
            return new PhraseStep(null, choicePromptService.ask(account, "“" + item.getContent() + "” chưa xong à? Bao lâu nữa mình nhắc lại?", null,
                    new ChoiceOption("10 phút nữa", "10 phút nữa nhắc lại"), new ChoiceOption("1 tiếng nữa", "1 tiếng nữa nhắc lại"), new ChoiceOption("Mai, cùng giờ", "mai nhắc lại")));
        return null;
    }

    /** Vừa nhắc nhiều việc cùng lúc mà câu trả lời không nói việc nào: hỏi lại thay vì đoán. */
    private PhraseStep which(AppUser user, long account, Reminder item, boolean chosen, String said) {
        if (chosen) return null;
        var several = conversationMemoryService.fired(account).stream().map(id -> reminders.any(user.getId(), id)).flatMap(Optional::stream).toList();
        if (several.size() < 2 || !several.stream().map(Reminder::getId).toList().contains(item.getId())) return null;
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (said.contains(first) && several.stream().filter(r -> ChatLanguage.fold(r.getContent()).startsWith(first)).count() == 1) return null;
        return new PhraseStep(null, choicePromptService.ask(account, "Mình vừa nhắc " + several.size() + " việc. Bạn đang nói việc nào?", null,
                several.stream().limit(6).map(r -> new ChoiceOption(r.getContent(), "lịch #" + r.getId() + ": " + said)).toArray(ChoiceOption[]::new)));
    }

    private static final class PartTime {
        static boolean of(String phrase) { return Pattern.compile(F + "\\b(?:sáng|trưa|chiều|tối|đêm)\\b").matcher(phrase).find(); }
    }

    // ------------------------------------------------------------------ lịch nhắc

    /** Lịch mà câu nói tới, cùng phần câu còn lại sau khi bỏ chỗ gọi tên lịch. */
    private record Ref(Reminder item, String rest, List<Reminder> several) {}

    private Ref refer(AppUser user, RecentItem recent, List<Reminder> items, String s) {
        String f = ChatLanguage.fold(s);
        var m = Pattern.compile("\\b(?:cai|lich|viec|muc|so)(?: so| thu)? (dau tien|dau|nhat|hai|ba|bon|sau cung|cuoi cung|cuoi|sau|[1-9])\\b(?!h|:|/| gio| ruoi| tieng| phut)").matcher(f);
        if (items.size() > 1 && m.find() && !(m.group().matches(".* (?:hai|ba|sau)") && !m.group().contains("thu") && !m.group(1).equals("sau"))) {
            int i = switch (m.group(1)) { case "dau tien", "dau", "nhat" -> 1; case "hai" -> 2; case "ba" -> 3; case "bon" -> 4; case "sau", "cuoi", "sau cung", "cuoi cung" -> items.size(); default -> Integer.parseInt(m.group(1)); };
            if (i <= items.size()) return new Ref(items.get(i - 1), cut(s, m.start(), m.end()), null);
        }
        m = Pattern.compile("\\b(?:cai |lich )(?:kia|con lai)\\b").matcher(f);
        if (m.find() && items.size() == 2 && recent.reminder() != null)
            return new Ref(items.get(items.get(0).getId().equals(recent.reminder()) ? 1 : 0), cut(s, m.start(), m.end()), null);
        m = Pattern.compile("\\b(?:cai |lich )?(?:luc )?(\\d{1,2})(?:h|g|:| gio)(\\d{2})?(?= (?:doi|doi lich|chuyen|sang|thanh|dat)|$)").matcher(f);
        if (items.size() > 1 && m.find() && (m.end() < f.length() || f.matches("^(?:thoi )?(?:huy|xoa|bo|khoi).*"))) {
            var at = LocalTime.of(Math.min(23, Integer.parseInt(m.group(1))), m.group(2) == null ? 0 : Math.min(59, Integer.parseInt(m.group(2))));
            var hits = items.stream().filter(r -> EverydayText.eventTime(r, user).equals(at) || EverydayText.eventTime(r, user).equals(at.plusHours(12))).toList();
            if (hits.size() == 1) return new Ref(hits.getFirst(), cut(s, m.start(), m.end()), null);
        }
        m = Pattern.compile("\\b(?:cai |lich )(?:buoi )?(sang|trua|chieu|toi)\\b(?= (?:doi|chuyen|sang|thanh|huy|bo)|$)").matcher(f);
        if (items.size() > 1 && m.find()) {
            String part = m.group(1);
            var hits = items.stream().filter(r -> { int h = EverydayText.eventTime(r, user).getHour(); return switch (part) { case "sang" -> h < 11; case "trua" -> h >= 11 && h < 14; case "chieu" -> h >= 12 && h < 18; default -> h >= 18; }; }).toList();
            if (hits.size() == 1) return new Ref(hits.getFirst(), cut(s, m.start(), m.end()), null);
        }
        return new Ref(null, s, null);
    }

    private static String cut(String s, int a, int b) { return (s.substring(0, a) + " " + s.substring(b)).replaceAll("\\s+", " ").strip(); }

    /** Phần còn lại là tên của đúng một lịch: trả về lịch đó. Trống khi không khớp lịch nào. */
    private static List<Reminder> named(List<Reminder> items, List<String> words) {
        String key = TextNormalizer.fold(String.join(" ", words));
        return key.length() < 2 ? List.of() : items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
    }

    private PhraseStep reminder(UserContext ctx, long account, RecentItem recent, String s, String g, String raw, LocalDateTime now, boolean talking) {
        var user = ctx.user();
        String low = TextNormalizer.lower(s);
        if (PAST.matcher(low).matches() || g.matches(".*\\b(?:neu|gia su|khong biet|ngan sach|khoan|ban tin|vi)\\b.*")
                || g.contains("ghi chu") && !g.matches("(?:them ghi chu|ghi chu them)\\b.*")) return null;
        var items = reminders.upcoming(user.getId());
        if (items.isEmpty()) return null;
        boolean live = recent.reminder() != null && ("R".equals(recent.last()) || "F".equals(recent.last()));
        boolean plain = plain(s);
        var ref = refer(user, recent, items, s);
        Reminder focus = ref.item() != null ? ref.item() : recent.reminder() == null ? null : items.stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null);
        boolean pointed = ref.item() != null;
        String t = ref.rest(), tf = ChatLanguage.fold(t), n = TimeWords.normalize(t, now.toLocalDate());

        // Hủy: "bỏ đi", "không cần nữa", "khỏi đá bóng nữa, xóa đi", "cái họp bỏ đi"
        if (tf.matches(".*\\b(?:huy|xoa|bo|khoi|dung nhac|go|dep|tat|dung lai|ngung|khong can|ko can|k can|hong can|khong nhac)\\b.*") && !tf.matches(".*\\d.*|.*\\bthi\\b.*") && timed(n) == null) {
            var words = left(t, DROP, plain);
            if (words.isEmpty() && focus != null && (live && !talking || pointed)) return drop(user, account, focus);
            if (!words.isEmpty() && words.size() <= 5) {
                var hits = named(items, words);
                if (hits.size() == 1) return drop(user, account, hits.getFirst());
                if (hits.size() > 1) return several(user, account, hits, "Bạn muốn hủy lịch nào?", i -> "hủy cái số " + i, now);
            }
        }
        if (raw.contains(",") && ChatLanguage.fold(raw).matches(".*\\b(?:huy|xoa|bo)\\b.*") && live && focus != null) {
            // "khỏi đá bóng nữa, xóa đi": tên lịch nằm ở vế trước
            var hits = named(items, left(raw.substring(0, raw.lastIndexOf(',')), DROP, plain));
            if (hits.size() == 1 && left(s, DROP, plain).isEmpty()) return drop(user, account, hits.getFirst());
        }
        if (focus != null && focus.isRecurring() && (live && !talking || pointed)) {
            var step = weekdays(ctx, account, focus, t, tf, n, plain, now);
            if (step != null) return step;
        }
        if (live && !talking && focus != null) {
            // Nhắc trước
            var early = span(n);
            if (early != null && tf.matches(".*\\b(?:nhac|bao)\\b.*") && tf.matches(".*\\b(?:truoc|som)\\b.*")
                    && left(early.rest(), Words.of(BASE, "nhắc báo trước sớm giờ khoảng nhớ thêm đặt"), plain).isEmpty())
                return reminderPhraseTranslator.changed(user, account, focus, null, null, false, (int) early.minutes(), null);
            // Lặp lại
            var every = Pattern.compile("\\b(?:(?:hang|moi|hằng|theo|dinh ky) (ngay|tuan|thang)|(ngay|hom|tuan|thang) nao cung|daily)\\b").matcher(tf);
            if (every.find() && timed(n) == null && left(t, Words.of(BASE, CHANGE, "nó hàng mỗi hằng theo ngày tuần tháng nào cũng hôm đều nhắc lặp chạy một 1 lần lịch cố định kỳ như cứ daily"), plain).isEmpty()) {
                var at = EverydayText.at(focus, user);
                String unit = every.group(1) != null ? every.group(1) : every.group(2) == null ? "ngay" : every.group(2);
                var rule = switch (unit) {
                    case "tuan" -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                    case "thang" -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
                    default -> Recurrence.daily(at.toLocalTime());
                };
                return reminderPhraseTranslator.changed(user, account, focus, at, rule, true, null, null);
            }
            var content = content(user, account, focus, s, tf, raw, now);
            if (content != null) return content;
        }
        // Hỏi lại lịch vừa đặt
        if (live && !talking && focus != null && !g.matches("(?:bay gio )?(?:la )?may gio roi.*|gio la may gio.*") && g.matches(".*\\b(?:may|nao|gi|chua|xem|doc|nhac lai)\\b.*") && timed(n) == null
                && left(s, Words.of(BASE, "ấy thế mấy giờ hôm nào đặt gì đấy lịch lúc rồi xem lại nhắc đọc chưa đã được lưu khi ngày bữa việc mai"), plain).isEmpty())
            return PhraseStep.say("📅 " + focus.getContent() + " · " + VnFormat.when(EverydayText.at(focus, user), now.toLocalDate())
                    + (focus.isRecurring() ? "\n🔁 " + focus.recurrenceRule().describe() : "") + "\nĐã đặt rồi, tới giờ mình nhắc bạn.");

        if (g.matches(".*\\b(?:may gio|khi nao|luc nao|hom nao|ngay nao)\\b.*") && timed(n) == null) {
            var hits = named(items, left(s, Words.of(BASE, "mấy giờ khi nào lúc hôm ngày ấy thế bữa"), plain));
            if (hits.size() == 1) return PhraseStep.say("📅 " + hits.getFirst().getContent() + " · " + VnFormat.when(EverydayText.at(hits.getFirst(), user), now.toLocalDate()));
        }
        // Lùi, sớm theo khoảng thời gian
        var span = span(n);
        boolean towards = tf.matches(".*\\b(?:toi|den|sang|thanh|luc)\\b.*\\d.*") && !tf.matches(".*\\b(?:lui|tre|muon|som|hoan|cham|them|cong) .*(?:tieng|phut|ngay|tuan|p)\\b.*");
        if (span != null && !towards && (!span.hours() || tf.matches(".*\\b(?:lui|tre|muon|som|them|cong|cham|hoan) (?:lai |hon |len |them )?\\d.*")) && tf.matches(".*\\b(?:lui|tre|muon|som|hoan|cham|them|cong|day|keo|noi|doi|len|xuong)\\b.*") && !tf.matches(".*\\b(?:nhac|bao) .*")) {
            var words = left(span.rest(), SHIFT_FILL, plain);
            var hits = words.isEmpty() ? List.<Reminder>of() : named(items, words);
            var item = words.isEmpty() ? focus : hits.size() == 1 ? hits.getFirst() : null;
            if (item != null && (!words.isEmpty() || pointed || live && !talking)) {
                boolean earlier = tf.matches(".*\\bsom\\b.*") || tf.matches(".*\\b(?:day|keo|doi|dua)?.*\\blen\\b.*") && !tf.matches(".*\\b(?:lui|tre|muon)\\b.*");
                return shift(user, account, item, earlier ? -span.minutes() : span.minutes());
            }
        }
        // Giờ hoặc ngày mới
        var timed = timed(n);
        if (timed == null || g.matches(".*\\b(?:chua|khong|duoc)\\b.*") && !raw.contains("được không") && !raw.contains("không phải") || n.matches(F + ".* (?:rồi|roi)(?: à| hả| sao| đấy)?$")) return null;
        var words = left(timed.rest(), TIME_FILL, plain);
        boolean also = tf.matches(".*\\b(?:cung vay|cung the|cung nhac|cung$|y vay|y nhu|nhu vay|y the)\\b.*|^(?:ca|them|dat them|copy sang) .*\\bnua$|^(?:ca|them|dat them) .*");
        if (also && timed.date() && !timed.clock() && live && !talking && focus != null && !focus.isRecurring()
                && left(timed.rest(), Words.of(BASE, CHANGE, "cũng vậy thế y như cả thêm nhắc giờ đó chang copy lịch lúc"), plain).isEmpty()) {
            var parsed = parser.parse("nhắc " + timed.phrase(), now);
            if (parsed.ok()) return PhraseStep.as("nhắc tôi " + VnFormat.time(EverydayText.eventTime(focus, user)).replace(':', 'h') + " " + parsed.eventAt().format(java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy")) + " " + focus.getContent());
        }
        if (live && !talking && !words.isEmpty() && timed.clock() && (also || ChatLanguage.fold(raw).matches("^(?:a )?(?:con|va|them|tien the|ca)\\b.*|.*\\bnua(?: nhe| nha)?$")) && named(items, words).isEmpty()) {
            String task = timed.rest().replaceFirst(F + "^(?:[\\s,:]|(?:à|còn|và|cả|thêm|đặt|nhắc|tiện thể|cái|nữa|lịch|mình|cho|giúp)(?=[\\s:]))+", "").replaceFirst(F + "(?:[\\s,]|(?<=\\s)(?:nữa|nhé|nha))+$", "").replaceAll("\\s+", " ").strip();
            if (task.length() >= 2) return PhraseStep.as("nhắc tôi " + timed.phrase() + " " + task);
        }
        if (also && !words.isEmpty()) return null;
        if (words.isEmpty()) {
            if (focus == null || !pointed && (!live || talking) && !(recent.at() > 0 && marked(raw))) return null;
            return reminderPhraseTranslator.moveTo(user, account, focus, timed.phrase(), now);
        }
        // "cái họp mai dời 9h": ngày đứng cạnh tên chỉ để gọi đúng lịch
        var hits = named(items, words);
        if (hits.isEmpty()) return null;
        String when = timed.phrase();
        if (timed.clock() && timed.date() && Pattern.compile(F + "\\b(?:mai|hôm nay|thứ \\S+|ngày \\S+)\\b.*\\b(?:dời|đổi|chuyển|sang)\\b").matcher(n).find()) {
            var clock = Pattern.compile(F + "\\b(?:dời|đổi|chuyển|sang|qua|thành)\\b(.*)$").matcher(n);
            if (clock.find() && timed(clock.group(1)) != null) when = timed(clock.group(1)).phrase();
        }
        final String value = when;
        if (hits.size() == 1) return reminderPhraseTranslator.moveTo(user, account, hits.getFirst(), value, now);
        return several(user, account, hits, "Bạn muốn đổi lịch nào sang " + value + "?", i -> "dời cái số " + i + " sang " + value, now);
    }

    /** Câu gọi đúng một khoản: "khoản ăn trưa là 55k", "tiền ăn trưa 55k chứ". */
    private static boolean rfNamed(String raw) {
        return ChatLanguage.fold(raw).matches(".*\\b(?:khoan|tien|bua)\\b.*");
    }

    private static boolean marked(String raw) {
        return ChatLanguage.fold(raw).matches(".*\\b(?:nham|moi dung|moi trung|co|chu|lon|sai|khong phai|doi|doi lai|sua|y minh|lich|dung ra)\\b.*|^(?:a|ma|u|thoi)\\b.*");
    }

    private PhraseStep drop(AppUser user, long account, Reminder item) {
        var prompt = edits.selectItem(user, account, true, item.getId(), true);
        return new PhraseStep(null, new OutgoingMessage("“" + item.getContent() + "” lúc " + VnFormat.time(EverydayText.eventTime(item, user)) + ". " + prompt.text(), prompt.buttons()));
    }

    private PhraseStep several(AppUser user, long account, List<Reminder> hits, String question, java.util.function.IntFunction<String> text, LocalDateTime now) {
        var all = reminders.upcoming(user.getId()).stream().map(Reminder::getId).toList();
        return new PhraseStep(null, choicePromptService.ask(account, question, null, hits.stream().limit(6)
                .map(r -> new ChoiceOption(r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), now.toLocalDate()), text.apply(all.indexOf(r.getId()) + 1))).toArray(ChoiceOption[]::new)));
    }

    private PhraseStep shift(AppUser user, long account, Reminder item, long minutes) {
        var old = EverydayText.at(item, user);
        var at = old.plusMinutes(minutes);
        var rule = item.isRecurring() ? item.recurrenceRule().changeTime(old.toLocalTime(), at.toLocalTime()) : null;
        return reminderPhraseTranslator.changed(user, account, item, at, rule, item.isRecurring(), null, null);
    }

    /** Đổi việc cần nhắc hoặc ghi thêm vào việc đó. */
    private PhraseStep content(AppUser user, long account, Reminder item, String s, String f, String raw, LocalDateTime now) {
        if (span(s) != null || timed(TimeWords.normalize(s, now.toLocalDate())) != null || MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(s)))) return null;
        String whole = raw.strip(), wf = ChatLanguage.fold(whole);
        var add = Pattern.compile("^(?:a |va |thoi )*(?:nho (?=mang|cam|dem|chuan bi|in |xin )|them ghi chu |ghi chu them:? |note them |ghi them |bo sung |nhac ca |nhac luon |nhac them |kem theo(?: la)? |them(?: la)? |va (?=mang|cam|dem))(?:la |nho )?(.+?)(?: nua| nhe| nha)*$").matcher(wf);
        if (wf.startsWith("va ") && !add.matches()) add = Pattern.compile("^va ((?:mang|cam|dem|chuan bi|nho) .+?)(?: nua| nhe| nha)*$").matcher(wf);
        if (add.matches()) {
            String extra = whole.substring(add.start(1), add.end(1));
            return reminderPhraseTranslator.changed(user, account, item, null, null, false, null, item.getContent() + " (" + extra + ")");
        }
        var rename = Pattern.compile("^(?:cho minh |a |nham[, ]+|thoi )*(?:(?:doi|sua|ghi|dat|chinh)(?: lai)? )?(?:(?:noi dung|ten|viec|tieu de)(?: lai)?(?: thanh| la| sang)|(?<=doi |sua |ghi |dat |lai )(?:lai )?(?:thanh|la|bang))(?: lai)? (.+?)(?: nhe| nha| di)*$|^thay bang (.+)$|^(?:doi|sua|ghi|chinh)(?: lai)? (?:thanh|la) (.+?)(?: nhe| nha| di)*$").matcher(wf);
        int at = -1, end = -1;
        if (rename.matches()) for (int i = 1; i <= 3 && at < 0; i++) if (rename.group(i) != null) { at = rename.start(i); end = rename.end(i); }
        var direct = Pattern.compile("^(?:a la |nham[, ]+(?:la )?|khong phai viec (?:do|nay)[, ]+(?:la )?)(.+?)(?: nhe| nha| moi dung)*$").matcher(wf);
        if (at < 0 && direct.matches()) { at = direct.start(1); end = direct.end(1); }
        if (at < 0) return null;
        String title = whole.substring(at, end).strip();
        return title.length() < 2 || title.matches("\\d+") ? null : reminderPhraseTranslator.changed(user, account, item, null, null, false, null, title);
    }

    /** Lịch lặp: nghỉ một hôm, bớt thứ, thêm thứ, riêng một thứ giờ khác. */
    private PhraseStep weekdays(UserContext ctx, long account, Reminder item, String t, String f, String n, boolean plain, LocalDateTime now) {
        var user = ctx.user();
        var rule = item.recurrenceRule();
        var next = EverydayText.at(item, user);
        boolean off = f.matches(".*\\b(?:nghi|khoi|tru|bo|khong nhac|khong can|thoi|dung)\\b.*");
        if (off && f.matches(".*\\b(?:mai|hom nay|bua nay|nay)\\b.*") && !CLOCK.matcher(n).find()
                && left(t, Words.of(BASE, "mai nay hôm bữa ngày nghỉ khỏi trừ bỏ nhắc không cần ra tạm một 1 đừng"), plain).isEmpty()) {
            var skipped = f.matches(".*\\bmai\\b.*") ? now.toLocalDate().plusDays(1) : now.toLocalDate();
            if (!next.toLocalDate().equals(skipped)) return null;
            return reminderPhraseTranslator.changed(user, account, item, rule.nextAfter(next), null, false, null, null);
        }
        if (rule.freq() != Recurrence.Freq.DAILY && rule.freq() != Recurrence.Freq.WEEKLY) return null;
        var days = days(f);
        if (days.isEmpty()) return null;
        var old = rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : EnumSet.copyOf(rule.days());
        var timed = timed(n);
        if (timed != null && timed.clock()) {
            if (days.size() != 1 || !old.containsAll(days) || !left(timed.rest(), Words.of(BASE, CHANGE, "riêng chỉ nhắc lúc vào hàng tuần"), plain).isEmpty()) return null;
            var parsed = parser.parse("nhắc " + timed.phrase().replaceAll(F + "(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|\\bt[2-7]\\b|chủ nhật|chu nhat|\\bcn\\b", " "), now.toLocalDate().atStartOfDay());
            if (!parsed.ok()) return null;
            var clock = PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), CLOCK.matcher(timed.phrase()).results().findFirst().map(x -> timed.phrase().substring(x.start())).orElse(timed.phrase()), rule.time());
            return reminderPhraseTranslator.split(ctx, item, days.iterator().next(), clock);
        }
        var kept = EnumSet.copyOf(old);
        off = f.matches(".*\\b(?:nghi|khoi|tru|bo|khong nhac|khong can|dung)\\b.*");
        if (off) kept.removeAll(days);
        else if (f.matches("^(?:them|ca)\\b.*|.*\\bnua$")) kept.addAll(days);
        else if (f.matches("^(?:chi|chi nhac)\\b.*|.*\\bthoi$|^thoi chi.*")) { kept.clear(); kept.addAll(days); }
        else return null;
        if (kept.isEmpty() || kept.equals(old) || !left(f.replaceAll("\\b(?:thu|t) ?(?:[2-7]|hai|ba|tu|nam|sau|bay)\\b|\\bchu nhat\\b|\\bcn\\b|\\bcuoi tuan\\b|\\bngay (?:thuong|lam viec|trong tuan)\\b", " "),
                Words.of(BASE, "nghi khoi tru bo nhac khong can ra them ca chi tu den toi ngay cac vao dung thoi va"), true).isEmpty()) return null;
        var changed = Recurrence.weekly(kept, rule.time());
        return reminderPhraseTranslator.changed(user, account, item, changed.nextAfter(now), changed, true, null, null);
    }

    private static Set<DayOfWeek> days(String f) {
        var out = EnumSet.noneOf(DayOfWeek.class);
        if (f.matches(".*\\bcuoi tuan\\b.*")) out.addAll(List.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        if (f.matches(".*\\bngay (?:thuong|lam viec|trong tuan)\\b.*")) out.addAll(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        var range = Pattern.compile("\\b(?:thu |t)([2-7]|hai|ba|tu|nam|sau|bay) (?:den|toi) (?:thu |t)?([2-7]|hai|ba|tu|nam|sau|bay|chu nhat|cn)\\b").matcher(f);
        if (range.find()) {
            int a = EverydayText.weekday(range.group(1)), b = range.group(2).matches("chu nhat|cn") ? 7 : EverydayText.weekday(range.group(2));
            for (int i = a; i <= b; i++) out.add(DayOfWeek.of(i));
        }
        var one = Pattern.compile("\\b(?:thu |t)([2-7]|hai|ba|tu|nam|sau|bay)\\b|\\b(chu nhat|cn)\\b").matcher(f);
        while (one.find()) out.add(DayOfWeek.of(one.group(2) != null ? 7 : EverydayText.weekday(one.group(1))));
        return out;
    }

    // ------------------------------------------------------------------ nợ

    private static final Words PAY = Words.of(BASE, "nó hắn ổng cổ ảnh chỉ họ ấy trả đưa gửi chuyển ck khoản nhận thu được trước bớt rồi đã thanh toán tiền hoàn");
    private static final Words MORE = Words.of(BASE, "nó hắn ổng cổ họ ấy vay mượn thêm tiếp lấy");

    private PhraseStep debt(long uid, long account, RecentItem recent, String s, String g, LocalDateTime now) {
        if (!"D".equals(recent.last()) || spending.awaiting(uid, account)) return null;
        if (spending.balances(uid).stream().anyMatch(ExpenseConversationService.Balance::receivable) && g.matches("(?:con )?(?:nhung )?ai (?:nua |con )?(?:chua tra|no|chua dua|chua gui)(?: minh| toi| tien)*|con (?:nhung )?ai(?: nua)?|(?:tong(?: cong)?|moi nguoi|ho|con)(?: (?:ho|moi nguoi|con|dang|phai))* (?:no|thu)(?: (?:minh|toi|la|tat ca))* (?:bao nhieu|nhieu|nhiu|bn).*")) return PhraseStep.as("ai nợ tôi?");
        var last = spending.lastBalance(uid, account).orElse(null);
        if (last == null) return null;
        boolean plain = plain(s);
        String who = last.name(), spoken = spokenMoney(s), m = ChatLanguage.fold(spoken);
        // "thứ 6 nhắc mình đòi nó": bot phải nhớ "nó" là ai
        if (g.matches(".*\\bnhac\\b.*")) {
            var ask = Pattern.compile("^(.*\\bnhac\\b(?: (?:minh|toi|tui))?(?: .*?)?) ?\\b(doi|hoi|goi|thu|tra)(?: (?:no|han|ong ay|ba ay|ho|ban ay))?(?: (?:tien|no))?$").matcher(g);
            if (ask.matches()) return PhraseStep.as(s.substring(0, ask.end(1)).strip() + " " + s.substring(ask.start(2), ask.end(2)) + " " + (ask.group(2).equals("tra") ? "" : "nợ ") + who + " " + last.amount() / 1000 + "k");
            return null;
        }
        var amount = Pattern.compile(EverydayText.AMT).matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            if (amount.find()) return null;
            String rf = ChatLanguage.fold(rest);
            if (g.matches("(?:da |vua |moi )?(?:nhan lai|tra them) .*") || rf.matches(".*\\b(?:nham|lon|sai|luc nay|hoi nay)\\b.*") && spending.lastDebtWasPayment(uid, account)) return null;
            if (rf.matches(".*\\b(?:vay|muon|lay) (?:them|tiep)\\b.*") || last.receivable() && rf.matches(".*\\bthem\\b.*") && left(rest, MORE, plain).isEmpty())
                return PhraseStep.as(last.receivable() ? "cho " + who + " vay thêm " + value : "vay thêm " + who + " " + value);
            if (rf.matches(".*\\b(?:tra|dua|gui|chuyen|ck|nhan|thu|hoan|thanh toan)\\b.*") && left(rest, PAY, plain).isEmpty())
                return PhraseStep.as(last.receivable() ? who + " trả tôi " + value : "đã trả " + who + " " + value);
            if (left(rest, MONEY_FILL, plain).isEmpty() && !spending.lastDebtWasPayment(uid, account))
                return PhraseStep.as(last.receivable() ? who + " nợ tôi " + value : "tôi nợ " + who + " " + value);
            // "Hoa cũng vay 300k", "còn Hoa 300k"
            var other = left(rest, Words.of(BASE, "cũng nữa vay mượn cả thêm"), plain);
            if (!other.isEmpty() && other.size() <= 3 && rf.matches(".*\\b(?:cung|nua|con|thi|ca|muon|vay)\\b.*") && last.receivable()) {
                String name = String.join(" ", other);
                var original = Pattern.compile("(?iu)" + Pattern.quote(name)).matcher(rest);
                if (original.find() && Character.isUpperCase(original.group().charAt(0))) return PhraseStep.as(original.group() + " mượn tôi " + value);
            }
            return null;
        }
        if (g.matches(".*\\b(?:tra|dua|gui|chuyen|ck|nhan|thanh toan|het no|xong no|chuyen khoan)\\b.*") && g.matches(".*\\b(?:het|du|xong|roi)\\b.*") && !g.matches(".*\\b(?:chua|khong|mai|se|hua)\\b.*")
                && left(s, Words.of(BASE, "nó hắn ổng cổ họ ấy trả đưa gửi chuyển ck khoản nhận hết đủ xong rồi nợ đã thanh toán tiền"), plain).isEmpty())
            return PhraseStep.as(last.receivable() ? who + " trả tôi " + last.amount() + "đ" : "đã trả hết nợ " + who);
        if (g.matches(".*\\b(?:bao nhieu|nhieu|nhiu|may|bn|bnh)\\b.*") && left(s, Words.of(BASE, "nó hắn ổng cổ họ ấy nợ thiếu bao nhiêu mấy bn bnh phải trả tiền tổng nhiu"), plain).isEmpty() && !g.matches(".*\\b(?:moi nguoi|tong cong)\\b.*"))
            return PhraseStep.as(last.receivable() ? who + " còn nợ tôi bao nhiêu?" : "tôi còn nợ " + who + " bao nhiêu?");
        return null;
    }

    // ------------------------------------------------------------------ khoản thu chi

    private PhraseStep money(long uid, long account, RecentItem recent, String s, String g, String raw, LocalDate today, boolean talking) {
        if (spending.awaiting(uid, account) || g.matches(".*\\b(?:nhac|neu|gia su|ngan sach|vi|muon)\\b.*") || TextNormalizer.lower(s).matches("(?U).*\\b(?:vay|mượn)\\b.*") && !g.matches("vay (?:la )?.*(?:bao nhieu|nhieu|tong).*")) return null;
        boolean live = "S".equals(recent.last()), plain = plain(s);
        var latest = spending.latest(uid, 20);
        if (latest.isEmpty() || !live && !"R".equals(recent.last()) && !"F".equals(recent.last()) && !rfNamed(raw)) return null;
        var current = recent.entry() == null ? null : latest.stream().filter(e -> e.id() == recent.entry()).findFirst().orElse(null);
        var batch = conversationMemoryService.batch(account, latest);
        String spoken = spokenMoney(s), m = ChatLanguage.fold(spoken), rf = ChatLanguage.fold(raw);
        boolean fixing = marked(raw) || rf.matches(".*\\b(?:quen|sua|cap nhat|chinh)\\b.*");

        var amount = Pattern.compile(EverydayText.AMT).matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1)), restF = ChatLanguage.fold(rest);
            if (amount.find()) {
                // "khoản 50k sửa thành 55k"
                var from = Pattern.compile("^(?:khoan|cai|mon) (\\S+) (?:sua|doi|chuyen)?(?: lai)? ?(?:thanh|sang|la) (\\S+)(?: .*)?$").matcher(m);
                if (!from.matches()) return null;
                long old = spending.value(from.group(1)), now = spending.value(from.group(2));
                var hits = latest.stream().filter(e -> e.amount() == old).toList();
                return hits.size() == 1 && now > 0 ? fix(uid, account, hits.getFirst(), from.group(2)) : null;
            }
            var words = left(rest, Words.of(BASE, CHANGE, "khoản tiền số hết gõ chính xác thực ra hóa hoá tăng giảm nâng hạ đơn món thêm cộng vào chi"), plain);
            // "50k" trơn có thể là khoản mới, nên không tự sửa khoản cũ
            if (words.isEmpty() && EverydayText.bareAmount(raw)) return null;
            if (live && current != null && restF.matches(".*\\b(?:giam|bot|tru)\\b.*") && !restF.matches(".*\\b(?:con|xuong|thanh|la)\\b.*")
                    && left(rest, Words.of(BASE, "giảm bớt trừ được đi khuyến mãi mại voucher mã tiền ra rồi"), plain).isEmpty()) {
                long less = current.amount() - spending.value(value);
                return less > 0 ? fix(uid, account, current, less + "đ") : null;
            }
            // "50k là ăn sáng": gọi lại tên của khoản vừa ghi
            var called = Pattern.compile("^" + EverydayText.AMT + " (?:do |nay |kia )?la (\\p{L}.+)$").matcher(m);
            if (live && current != null && called.matches() && spending.value(value) == current.amount() && ClauseSplitter.SPENT.matcher(called.group(2)).matches()) return PhraseStep.as("sửa khoản #" + current.id() + " thành " + spoken.substring(called.start(2)));
            // "khoản trước là 45k", "khoản đầu là 45k": hỏi đúng khoản nào
            if (!rf.matches("(?:sua|doi|chinh|cap nhat) .*") && restF.matches(".*\\b(?:khoan|cai|mon) (?:truoc|dau|dau tien|kia|thu \\S+)\\b.*") && latest.size() > 1 && left(rest, Words.of(BASE, CHANGE, "khoản món tiền trước đầu tiên thứ nhất hai ba"), plain).isEmpty())
                return choose(account, latest, "Bạn muốn sửa khoản nào thành " + EverydayText.money(spending.value(value)) + "?", e -> "sửa khoản #" + e.id() + " " + value);
            if (words.isEmpty() && current != null && (live || fixing || restF.matches(".*\\b(?:khoan|mon)\\b.*"))) {
                if (restF.matches(".*\\b(?:them|cong)\\b.*")) return fix(uid, account, current, current.amount() + spending.value(value) + "đ");
                return fix(uid, account, current, value);
            }
            // "thêm 20k tiền nước vào khoản đó": cộng vào chính khoản này
            if (live && current != null && restF.matches(".*\\b(?:them|cong)\\b.*\\b(?:vao|cho) (?:khoan|cai|hoa don|do|mon)\\b.*")) return fix(uid, account, current, current.amount() + spending.value(value) + "đ");
            if (words.isEmpty() || words.size() > 4) return null;
            var hit = EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit == null) {
                // "bữa trưa" cũng là "ăn trưa"
                String meal = TextNormalizer.fold(String.join(" ", words)).replaceFirst("^bua ", "");
                hit = EverydayText.byLabel(latest, meal);
            }
            if (hit != null && rf.matches("sua .*") && !rf.matches(".*\\b(?:thanh|lai|khoan|cai|mon|tien|con|la)\\b.*")) return null;
            boolean added = restF.matches(".*\\b(?:them|cong|nua)\\b.*");
            if (hit != null && !added) {
                if (fixing || restF.matches(".*\\b(?:la|khoan|cai|mon)\\b.*")) return fix(uid, account, hit, value);
                // "ăn trưa 45k thôi" sau khi đã có khoản ăn trưa: sửa hay là khoản khác, để người dùng chọn
                boolean same = ChatLanguage.fold(hit.label()).equals(TextNormalizer.fold(String.join(" ", words))) && rf.matches(".*\\b(?:thoi|a)$");
                if (batch.contains(hit) || same) return new PhraseStep(null, choicePromptService.ask(account, "“" + hit.label() + "” đang là " + EverydayText.money(hit.amount()) + ". Bạn muốn sửa thành " + EverydayText.money(spending.value(value)) + " hay ghi thêm một khoản?", null,
                        new ChoiceOption("Sửa thành " + EverydayText.money(spending.value(value)), "sửa khoản #" + hit.id() + " " + value), new ChoiceOption("Ghi thêm một khoản " + EverydayText.money(spending.value(value)), "chi " + hit.label() + " " + value)));
                return null;
            }
            var near = current != null ? current : batch.isEmpty() ? null : batch.getFirst();
            if (hit == null && live && near != null && !near.income() && near.day().equals(today) && (added || rf.matches("^(?:a )?(?:quen|con|ca|va|voi)\\b.*")) && !restF.matches(".*\\b(?:ho|nguoi ta|ban|bao|noi|khac|kia)\\b.*"))
                return PhraseStep.as("chi " + String.join(" ", words) + " " + value);
            return null;
        }
        // Số trơn: "60 mới đúng", "rau 20 chứ"
        var bare = Pattern.compile("^(.*?)\\b(\\d{1,3})\\b(.*)$").matcher(g);
        if (bare.matches() && fixing && live && timed(TimeWords.normalize(s, today)) == null) {
            var words = left(bare.group(1) + " " + bare.group(3), MONEY_FILL, true);
            var hit = words.isEmpty() ? current : EverydayText.byLabel(latest, String.join(" ", words));
            if (hit != null && hit.amount() % 1000 == 0 && hit.amount() < 1_000_000) return fix(uid, account, hit, bare.group(2) + "k");
        }
        if (!live && !fixing) return null;
        // Ngày khác
        var past = Pattern.compile("(hom qua|hqua|hom wa|h\\.qua|toi qua|hom kia|bua qua|(?:ngay )?\\d{1,2}/\\d{1,2}|ngay \\d{1,2})").matcher(g);
        if (live && !(talking && rf.matches("(?:con|the|vay|va)\\b.*")) && !rf.matches("(?:con|the|vay) .*|.*\\b(?:thi sao|sao)$") && past.find() && !past.find(past.end())) {
            past.find(0);
            String rest = s.substring(0, past.start()) + " " + s.substring(past.end());
            boolean all = ChatLanguage.fold(rest).matches(".*\\b(?:ca hai|ca 2|ca ba|ca \\d|tat ca|het)\\b.*");
            if (left(rest.replaceAll(F + "\\bcả (?:hai|ba|bốn|\\d)\\b|\\btất cả\\b", " "), DAY_FILL, plain).isEmpty()) {
                String word = past.group().replaceFirst("^(?:hqua|hom wa|h\\.qua|toi qua|bua qua)$", "hom qua").replaceFirst("^ngay ", "");
                var date = EverydayText.pastDay(word.matches("\\d{1,2}") ? word + "/" + today.getMonthValue() : word, today);
                if (date == null) return PhraseStep.say("Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.");
                String shown = date.equals(today.minusDays(1)) ? "hôm qua" : date.getDayOfMonth() + "/" + date.getMonthValue();
                var together = batch.size() > 1 ? batch : all ? latest.stream().limit(2).toList() : List.<ExpenseConversationService.EntryView>of();
                if (all && together.size() > 1) {
                    together.forEach(e -> spending.moveEntry(uid, e.id(), date));
                    return PhraseStep.say("Đã chuyển " + together.size() + " khoản sang ngày " + EverydayText.DAY.format(date) + ": " + EverydayText.labels(together.stream().sorted(Comparator.comparingLong(ExpenseConversationService.EntryView::id)).toList()) + ".");
                }
                if (current == null || batch.size() > 1 && batch.contains(current)) return null;
                return spending.entryFocus(uid, account) == current.id() ? PhraseStep.as("khoản này là " + shown) : PhraseStep.say(spending.moveEntry(uid, current.id(), date));
            }
        }
        // Xóa
        if (g.matches(".*\\b(?:xoa|bo|huy|go|khong tinh|thua|undo|hoan tac)\\b.*") && !g.matches(".*\\d.*")) {
            var words = left(s, Words.of(BASE, "xóa xoá bỏ hủy huỷ gỡ không tính thừa undo hoàn tác khoản món sổ khỏi ra ghi rồi tiền chi giao dịch"), plain);
            if (words.isEmpty() && current != null && live) return PhraseStep.as("xóa khoản #" + current.id());
            if (g.matches(".*\\b(?:khoan|cai|mon) (?:truoc|kia)\\b.*") && latest.size() > 1 && live && left(s, Words.of(BASE, "xóa xoá bỏ hủy huỷ khoản món trước đầu tiên"), plain).isEmpty())
                return choose(account, latest, "Bạn muốn xóa khoản nào?", e -> "xóa khoản #" + e.id());
            String source = raw.contains(",") && words.isEmpty() ? raw.substring(0, raw.lastIndexOf(',')) : null;
            var hit = words.isEmpty() ? source == null ? null : EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", left(source, Words.of(BASE, "không mua lấy khoản món tiền"), plain)))) : EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit != null && (live || g.matches(".*\\b(?:khoan|mon|tien)\\b.*"))) return PhraseStep.as("xóa khoản #" + hit.id());
        }
        if (!live) return null;
        if (current != null) {
            if (g.matches("(?:cai|khoan)(?: nay| do)? (?:la |ghi )?(?:khoan |tien )?thu(?: nhap| vao)?(?: ma| chu| co| day)*|(?:minh )?nhan duoc(?: ma| chu| day)*") || rf.matches("(?:minh )?(?:nhan duoc|thu) (?:chu )?khong phai (?:la )?chi.*"))
                return PhraseStep.say(spending.flipEntry(uid, current.id(), true));
            var rename = Pattern.compile("^(?:(?:doi|sua|ghi|dat)(?: lai)? )?(?:(?:noi dung|ten|tieu de)(?: lai)?(?: thanh| la| sang)|(?<=ghi |lai )la) (.+?)(?: nhe| nha| di)*$").matcher(rf);
            if (rename.matches() && !MoneyMention.has(rename.group(1))) return PhraseStep.as("sửa khoản #" + current.id() + " thành " + raw.strip().substring(rename.start(1), rename.end(1)));
            var remark = Pattern.compile("^(?:them )?ghi chu(?: them)?(?: la|:)? (?:la )?(.+?)(?: nhe| nha)*$").matcher(rf);
            if (remark.matches() && !MoneyMention.has(remark.group(1))) return PhraseStep.as("sửa khoản #" + current.id() + " thành " + current.label() + " (" + raw.strip().substring(remark.start(1), remark.end(1)) + ")");
            var tag = Pattern.compile("^(?:(?:xep|chuyen|cho|phan loai|tinh|gan|dua)(?: no| khoan nay| cai nay)? ?(?:vao|sang|la)?(?: nhom| muc| loai)?|nhom|muc) (.+?)(?: nhe| nha| di)*$").matcher(g);
            if (tag.matches()) {
                String category = spending.exactCategory(tag.group(1));
                if (category != null) return spending.entryFocus(uid, account) == current.id() ? PhraseStep.as("khoản này là " + category) : PhraseStep.say(spending.tagEntry(uid, current.id(), category));
            }
            // "thêm ly nữa": mua thêm đúng món đó
            if (g.matches(".*\\b(?:them|lan nua|y het|y chang)\\b.*") && spending.categoryIn(g) == null && !g.matches(".*\\d{2,}.*") && left(s, Words.of(BASE, "thêm một 1 cái ly cốc phần lần tô bát dĩa suất vé chai lon hộp gói chiếc y chang hệt mua ghi lại như"), plain).isEmpty()
                    && !g.matches("(?:thoi )?(?:them|lai)(?: di)?"))
                return PhraseStep.as((current.income() ? "thu " : "chi ") + current.label() + " " + current.amount() + "đ");
        }
        if (current != null && g.matches("(?:ghi )?(?:sai|nham|lon)(?: roi| tien| so tien| mat| het| roi do)*"))
            return conversationMemoryService.awaitAmount(account, "Khoản “" + current.label() + "” đang là " + EverydayText.money(current.amount()) + ". Đúng là bao nhiêu? Bạn gửi số tiền đúng, ví dụ “60k”, hoặc nhắn “xóa đi”. Chưa sửa.", current.id());
        if (g.matches("thu tru chi (?:con |la |con lai )*(?:bao nhieu|nhieu|nhiu|bn).*")) return PhraseStep.as("còn bao nhiêu tiền?");
        // Hỏi tổng ngay sau khi ghi
        if (spending.categoryIn(g) == null && !g.matches("tong chi .*|.*\\b(?:tat ca|ca nhan|chuyen)\\b.*|con .*") && g.matches(".*\\b(?:bao nhieu|nhieu|nhiu|bn|bnh|may|tong|bao nhiu)\\b.*") && left(s, Words.of(BASE, "tổng cộng bao nhiêu nhiu nhiêu bn bnh hnay mấy hết rồi r tính xem giờ đến tới từ sáng cả ngày hôm nay bữa ni chừ tiêu chi xài đốt tốn tiền được tất"), plain).isEmpty())
            return PhraseStep.as("tổng chi hôm nay");
        return null;
    }

    private PhraseStep choose(long account, List<ExpenseConversationService.EntryView> latest, String question, java.util.function.Function<ExpenseConversationService.EntryView, String> text) {
        return new PhraseStep(null, choicePromptService.ask(account, question, null, latest.stream().limit(4)
                .map(e -> new ChoiceOption(e.label() + " · " + EverydayText.money(e.amount()) + " · " + e.day().getDayOfMonth() + "/" + e.day().getMonthValue(), text.apply(e))).toArray(ChoiceOption[]::new)));
    }

    /** "năm triệu rưỡi" không kèm chữ nào về tiền vẫn là tiền khi đang nói về một khoản. */
    private static String spokenMoney(String s) {
        return MoneyWords.expand("chi " + s).replaceFirst("^chi ", "");
    }

    private PhraseStep fix(long uid, long account, ExpenseConversationService.EntryView entry, String amount) {
        long n = spending.value(amount);
        if (n <= 0) return null;
        String value = n % 1000 == 0 ? n / 1000 + "k" : n + "đ";
        return PhraseStep.as(spending.entryFocus(uid, account) == entry.id() ? "sửa thành " + value : "sửa khoản #" + entry.id() + " " + value);
    }

    // ------------------------------------------------------------------ ghi chú

    private PhraseStep note(AppUser user, long account, RecentItem recent, String s, String g, String f) {
        boolean live = "N".equals(recent.last()) && recent.note() != null, plain = plain(s);
        String text = live ? edits.noteText(user.getId(), recent.note()).orElse(null) : null;
        // Nội dung nhạy cảm và các lệnh sửa, xóa quen thuộc đã có bộ ghi chú lo, kèm kiểm tra phiên bản
        if (text != null && !ChatLanguage.sensitive(text) && !g.matches("(?:xoa|sua|doi|chinh|cap nhat) (?:lai |thanh |sang )?[^ ]*(?: [^ ]+)?|xoa\\b.*|huy")) {
            if (g.matches(".*\\b(?:gi|xem|doc|gui lai|moi nhat)\\b.*") && g.matches(".*\\b(?:vua|moi|cai|do|nay|lai)\\b.*") && left(s, Words.of(BASE, "gì đấy lưu ghi chú note đọc xem gửi mới nhất nhắc rồi đã"), plain).isEmpty())
                return PhraseStep.say("📝 #" + recent.note() + " " + text);
            if (g.matches(".*\\b(?:xoa|bo|huy|go|khong can luu|khoi luu)\\b.*") && left(s, DROP, plain).isEmpty())
                return PhraseStep.as("xóa đi");
            var add = Pattern.compile("^(?:a |va )*(?:them(?: la| vao do| vao)?|ghi them|bo sung(?: them)?|note them|ghi chu them:?)(?: la)? (.+?)(?: nua| nhe| nha)*$").matcher(f);
            if (add.matches() && !f.matches(".*\\b(?:vao|ra) (?:ghi chu|so tay|muc|note)\\b.*|them (?:ghi chu|note|muc)\\b.*")) return PhraseStep.as("sửa ghi chú #" + recent.note() + " thành " + text + ", " + s.substring(Math.max(0, s.length() - f.length()) + add.start(1), Math.max(0, s.length() - f.length()) + add.end(1)));
            var value = left(s, Words.of(BASE, CHANGE, "rồi giờ bây thành"), plain);
            if (value.size() == 1 && !f.equals(ChatLanguage.fold(value.getFirst())) && !MoneyMention.has(g) && value.getFirst().matches("[\\p{L}\\d-]*\\d[\\p{L}\\d-]*") && ChatLanguage.fold(text).matches(".*\\d.*"))
                return PhraseStep.as("sửa ghi chú #" + recent.note() + " thành " + ItemEditText.replaceValue(text, original(s, value.getFirst())));
        }
        // "mã két giờ là 9999": gọi đúng tên một ghi chú đã lưu
        var named = Pattern.compile("^(?:sua|doi|cap nhat)?(?: lai)? ?(.{2,40}?) (?:(?:doi|sua|chuyen)(?: lai)? (?:thanh|sang)|gio la|bay gio la|gio doi thanh|thanh|sang|moi la)? ?([a-z\\d-]*\\d[a-z\\d-]*)(?: roi)?$").matcher(g);
        if (named.matches() && !MoneyMention.has(g) && g.matches(".*\\b(?:sua|doi|cap nhat|gio la|thanh)\\b.*")) {
            var hit = edits.noteNamed(user.getId(), named.group(1).strip());
            if (hit.isPresent()) return PhraseStep.as("sửa ghi chú #" + hit.get().getKey() + " thành " + ItemEditText.replaceValue(hit.get().getValue(), s.substring(named.start(2), named.end(2))));
        }
        return null;
    }

    private static String original(String s, String lower) {
        var m = Pattern.compile("(?iu)" + Pattern.quote(lower)).matcher(s);
        return m.find() ? m.group() : lower;
    }

    // ------------------------------------------------------------------ hỏi nối: "còn hôm qua?"

    private PhraseStep topic(AppUser user, long account, TalkTopic topic, String s, String g, LocalDateTime now) {
        var today = now.toLocalDate();
        var m = Pattern.compile("^(?:a )?(?:(?:the con|vay con|con ca|con|the|vay|va|rieng|chi|tinh|trong do|gom ca) )?(.+?)(?: (?:thi sao|thi bao nhieu|thi|the nao|sao nhi|sao|nhieu|nhiu|bao nhieu|het may|het bao nhieu|nua|thoi|nhi|co gi khong|co gi|roi|tong bao nhieu))*$").matcher(g);
        if (!m.matches()) return null;
        String x = m.group(1).replaceFirst("^o ", "").strip(), spoken = s.substring(m.start(1), m.end(1)).strip();
        if (g.matches(".*\\b(?:thang|tuan|nam) (?:vua )?roi\\b.*")) return topic.kind().equals("Q") ? PhraseStep.NONE : null;
        boolean bare = g.equals(x);
        String when = switch (x) {
            case "ca tuan", "tuan", "ca tuan nay" -> "tuan nay";
            case "ca thang", "thang" -> "thang nay";
            case "nay", "hnay", "bua nay" -> "hom nay";
            case "hqua" -> "hom qua";
            default -> x;
        };
        boolean period = when.matches("hom (?:nay|qua|kia)|tuan (?:nay|truoc|sau|toi)|thang (?:nay|truoc|sau|\\d{1,2})|(?:ngay )?mai|mot|ngay (?:kia|mot)|cuoi tuan|(?:thu |t)(?:[2-7]|hai|ba|tu|nam|sau|bay)|chu nhat|cn|(?:sang|trua|chieu|toi)(?: nay| mai)?|\\d{1,2}/\\d{1,2}|ngay \\d{1,2}");
        switch (topic.kind()) {
            case "Q" -> {
                if (period && when.matches("hom.*|tuan (?:nay|truoc)|thang (?:nay|truoc|\\d+)|\\d.*"))
                    return g.matches("(?:(?:con|the|vay) )?" + Pattern.quote(when) + "(?: thi sao| nua)?") ? PhraseStep.NONE : PhraseStep.as("còn " + accent(when));
                String asked = EverydayText.period(g, today);
                if (g.matches(".*\\b(?:lon nhat|ton nhat|to nhat|nhieu nhat|dat nhat|cao nhat)\\b.*") && !asked.isEmpty()) return moneyPhraseTranslator.biggest(user.getId(), account, asked, today);
                // Câu đã nêu cả nhóm lẫn kỳ thì bộ thu chi hiểu trọn vẹn
                if (x.matches(".*\\b(?:hom|tuan|thang|thg|t\\d{1,2}|ngay|bua|nam)\\b.*")) return PhraseStep.NONE;
                String kept = topic.detail() == null || topic.detail().isEmpty() ? "hôm nay" : topic.detail();
                if (g.matches(".*\\b(?:lon nhat|ton nhat|to nhat|nhieu nhat|dat nhat|cao nhat)\\b.*")) return moneyPhraseTranslator.biggest(user.getId(), account, kept, today);
                if (g.matches("(?:liet ke|ke|chi tiet|cu the|xem)(?: ra| tung khoan| chi tiet| cu the| xem| di| tung cai)*|(?:gom|co)(?: nhung)?(?: khoan)? (?:gi|nao)|tung khoan(?: di| xem)?")) return PhraseStep.as("chi tiết thu chi " + kept);
                String category = spending.categoryIn(x);
                if (category == null && g.matches("(?:rieng|chi) .+") && !period && x.split(" ").length <= 3 && !x.matches(".*\\b(?:hom|tuan|thang|ngay|bua|nam)\\b.*")) return PhraseStep.as("tổng chi " + spoken + " " + kept);
                if (category != null && !MoneyMention.has(g) && left(x.replaceAll("\\b(?:do|xe)\\b", " "), Words.of(BASE), true).size() <= 3) return PhraseStep.as("tổng chi " + category + " " + kept);
            }
            case "A" -> {
                if (!period) return null;
                String part = when.replaceFirst("^(sang|trua|chieu|toi)(?: (?:nay|mai))?$", "$1");
                if (part.matches("sang|trua|chieu|toi")) {
                    var date = when.endsWith(" mai") ? today.plusDays(1) : when.endsWith(" nay") ? today : LocalDate.parse(topic.detail());
                    return agendaPhraseTranslator.showAgenda(user, account, date, date, part, today);
                }
                var range = range(when, today);
                return range == null ? null : agendaPhraseTranslator.showAgenda(user, account, range[0], range[1], "", today);
            }
            case "W" -> {
                String[] old = (topic.detail() + "|").split("\\|", -1);
                if (period) return PhraseStep.as("thời tiết " + (old[0].isEmpty() ? "" : "ở " + old[0] + " ") + accent(when));
                var there = Pattern.compile("^(.+?) (?:o do|o day|trong do|o day|do|day)$|^(?:do|day|trong do|o day) (.+)$").matcher(x);
                if (there.matches()) {
                    String time = there.group(1) != null ? there.group(1) : there.group(2);
                    if (range(time, today) != null) return PhraseStep.as("thời tiết " + (old[0].isEmpty() ? "" : "ở " + old[0] + " ") + accent(time));
                }
                if (!bare || Character.isUpperCase(spoken.charAt(0))) {
                    String place = spoken.replaceFirst(F + "^(?:ở|trong|tại|ngoài) ", "").strip();
                    if (place.matches("(?U)\\p{Lu}[\\p{L} ]{1,30}")) return PhraseStep.as("thời tiết ở " + place + " " + (old[1].isEmpty() ? "hôm nay" : old[1]));
                }
            }
            case "X" -> {
                String value = EverydayText.amountOnly(s, MONEY_FILL, "đúng");
                if (value != null) return PhraseStep.as("sửa khoản #" + topic.detail() + " " + value);
            }
            case "T" -> { if (x.matches("(?:tin )?(?:the thao|bong da|kinh te|kinh doanh|the gioi|phap luat|giai tri|cong nghe|suc khoe|giao duc|thoi su).*")) return PhraseStep.as("tin " + spoken.replaceFirst(F + "^tin ", "").replaceFirst(F + " có gì.*", "")); }
            case "B" -> {
                String value = EverydayText.amountOnly(s, MONEY_FILL, "ít nhiều quá đặt ngân sách hạn mức");
                if (value != null) return PhraseStep.as("đặt ngân sách " + topic.detail() + " " + value);
                var other = Pattern.compile(EverydayText.AMT).matcher(ChatLanguage.fold(MoneyWords.expand(s)));
                String category = spending.categoryIn(g);
                if (category != null && g.matches(".*\\bcon\\b.*\\b(?:bao nhieu|nhieu|nhiu|bn)\\b.*")) return PhraseStep.as("ngân sách " + category + " còn bao nhiêu?");
                if (other.find() && category != null) return PhraseStep.as("đặt ngân sách " + category + " " + EverydayText.compact(other.group(1)));
                if (g.matches("(?:con|xai|tieu|da tieu|da xai|chi)?(?: lai| duoc tieu| duoc xai| duoc)?(?: het)? ?(?:bao nhieu|nhieu|nhiu|may|bn)(?: nua| roi)*")) return PhraseStep.as("ngân sách " + topic.detail() + " còn bao nhiêu?");
            }
            case "G" -> {
                if (g.matches("(?:thoi )?(?:tat|bo|huy|dung)(?: di| ban tin| no di)*")) return PhraseStep.as("/bantin tat");
                var old = LocalTime.parse(topic.detail());
                String n = TimeWords.normalize(s, today);
                var span = span(n);
                if (span != null && left(span.rest(), SHIFT_FILL, plain(s)).isEmpty() && g.matches(".*\\b(?:som|tre|muon|lui)\\b.*")) return PhraseStep.as("/bantin " + old.plusMinutes(g.contains("som") ? -span.minutes() : span.minutes()) + " giu");
                var timed = timed(n);
                if (timed != null && timed.clock() && left(timed.rest(), TIME_FILL, plain(s)).isEmpty()) {
                    var parsed = parser.parse("nhắc " + timed.phrase(), today.atStartOfDay());
                    if (parsed.ok()) return PhraseStep.as("/bantin " + EverydayText.near(parsed.eventAt().toLocalTime(), timed.phrase(), old) + " giu");
                }
            }
            default -> { }
        }
        return null;
    }

    private static String accent(String when) {
        return when.replaceFirst("^hom nay$", "hôm nay").replaceFirst("^hom qua$", "hôm qua").replaceFirst("^hom kia$", "hôm kia").replaceFirst("^tuan nay$", "tuần này").replaceFirst("^tuan truoc$", "tuần trước")
                .replaceFirst("^tuan (?:sau|toi)$", "tuần tới").replaceFirst("^thang nay$", "tháng này").replaceFirst("^thang truoc$", "tháng trước").replaceFirst("^thang (\\d+)$", "tháng $1").replaceFirst("^(?:ngay )?mai$", "ngày mai")
                .replaceFirst("^(?:mot|ngay mot|ngay kia)$", "ngày kia").replaceFirst("^cuoi tuan$", "cuối tuần").replaceFirst("^(?:chu nhat|cn)$", "chủ nhật").replaceFirst("^(?:thu |t)(\\S+)$", "thứ $1")
                .replaceFirst("^ngay (\\d+)$", "ngày $1");
    }

    private static LocalDate[] range(String when, LocalDate today) {
        LocalDate a, b;
        if (when.matches("hom nay")) a = b = today;
        else if (when.matches("(?:ngay )?mai")) a = b = today.plusDays(1);
        else if (when.matches("mot|ngay (?:kia|mot)")) a = b = today.plusDays(2);
        else if (when.equals("tuan nay")) { a = today; b = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (when.matches("tuan (?:sau|toi)")) { a = today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)); b = a.plusDays(6); }
        else if (when.equals("cuoi tuan")) { b = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); a = b.minusDays(1).isBefore(today) ? today : b.minusDays(1); }
        else if (when.equals("thang nay")) { a = today; b = YearMonth.from(today).atEndOfMonth(); }
        else if (when.equals("thang sau")) { a = YearMonth.from(today).plusMonths(1).atDay(1); b = YearMonth.from(a).atEndOfMonth(); }
        else {
            var d = days(when);
            if (d.size() == 1) a = b = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(d.iterator().next()));
            else { a = b = EverydayText.onDate(accent(when), today); if (a == null) return null; }
        }
        return new LocalDate[]{a, b};
    }
}
