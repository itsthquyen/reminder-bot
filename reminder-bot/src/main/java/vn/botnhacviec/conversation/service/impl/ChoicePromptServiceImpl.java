package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.dto.ChoiceList;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.ProposedReminder;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ChoicePromptServiceImpl implements ChoicePromptService {

    private final ConversationFocusService focus;
    private final TimeProvider time;
    private final ExpenseConversationService spending;
    private final ExpenseEntryService expenseEntryService;
    private final ConversationMemoryService conversationMemoryService;

    public ChoicePromptServiceImpl(
            ConversationFocusService focus,
            TimeProvider time,
            ExpenseConversationService spending, ExpenseEntryService expenseEntryService,
            ConversationMemoryService conversationMemoryService) {
        this.focus = focus;
        this.time = time;
        this.spending = spending;
        this.expenseEntryService = expenseEntryService;
        this.conversationMemoryService = conversationMemoryService;
    }

    @Override
    public OutgoingMessage ask(long account, String question, String template, ChoiceOption... options) {
        String token = Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(1L << 40), 36);
        focus.put(account, FocusSlot.CHOICES, new ChoiceList(token, List.of(options), template), time.now().getEpochSecond() + 600);
        var rows = new ArrayList<List<OutgoingMessage.Button>>();
        for (int i = 0; i < options.length; i++) rows.add(List.of(new OutgoingMessage.Button(options[i].label().length() > 40 ? options[i].label().substring(0, 39) + "…" : options[i].label(), "opt:" + token + ":" + i)));
        return new OutgoingMessage(question + "\nBấm chọn, hoặc nhắn số từ 1 đến " + options.length + ".", rows);
    }

    @Override
    public String option(long account, String data) {
        var o = focus.get(account, FocusSlot.CHOICES, ChoiceList.class);
        String[] p = data.split(":");
        if (o == null || p.length != 3 || !p[1].equals(o.token()) || !p[2].matches("\\d") || Integer.parseInt(p[2]) >= o.items().size()) return null;
        focus.clear(account, FocusSlot.CHOICES);
        return o.items().get(Integer.parseInt(p[2])).text();
    }

    @Override
    public OutgoingMessage askTime(UserContext ctx, String task) {
        long account = ctx.account().getId();
        conversationMemoryService.waitForTime(account, task);
        var now = time.nowIn(ctx.user().zone());
        boolean late = now.getHour() >= 19;
        return ask(account, "Bạn muốn mình nhắc “" + task + "” lúc nào? Trả lời ngày giờ, ví dụ “mai 8h” hoặc “30 phút nữa”. Chưa đặt lịch.", null,
                new ChoiceOption("30 phút nữa", "nhắc tôi 30 phút nữa " + task),
                late ? new ChoiceOption("Sáng mai 08:00", "nhắc tôi 8h sáng mai " + task) : new ChoiceOption("Tối nay 20:00", "nhắc tôi 20h hôm nay " + task),
                late ? new ChoiceOption("Tối mai 20:00", "nhắc tôi 20h mai " + task) : new ChoiceOption("Sáng mai 08:00", "nhắc tôi 8h sáng mai " + task));
    }

    @Override
    public OutgoingMessage unsure(long account, String text, boolean question, OutgoingMessage plain) {
        String s = text.strip();
        if (s.length() < 3 || s.length() > 200 || s.startsWith("/") || ChatLanguage.sensitive(s) || !s.matches("(?sU).*\\p{L}{2,}.*")) return plain;
        if (question) return ask(account, "🤔 Mình không thấy bạn lưu thông tin này. Bạn muốn xem gì?", null,
                new ChoiceOption("📅 Lịch sắp tới", "/list"), new ChoiceOption("💰 Chi tiêu hôm nay", "tổng chi hôm nay"), new ChoiceOption("📝 Ghi chú đã lưu", "/ghichu"));
        return ask(account, "🤔 Mình chưa thấy thời gian trong câu này nên chưa làm gì. Bạn muốn làm gì với “" + (s.length() > 60 ? s.substring(0, 59) + "…" : s) + "”?", null,
                new ChoiceOption("⏰ Nhắc mình việc này", "nhắc tôi " + s), new ChoiceOption("📝 Lưu thành ghi chú", "ghi: " + s), new ChoiceOption("🔎 Tìm trong ghi chú", "/tim " + s));
    }

    @Override
    public OutgoingMessage choices(long uid, long account, String text, OutgoingMessage reply) {
        if (!reply.buttons().isEmpty()) return reply;
        String spoken = MoneyWords.expand(TextNormalizer.nfc(text).strip().replaceFirst("[.!?]+$", ""));
        if (reply.text().startsWith("Đây là tiền vào hay tiền ra")) {
            var m = Pattern.compile(EverydayText.AMT).matcher(ChatLanguage.fold(spoken));
            if (!m.find()) return reply;
            String amount = EverydayText.compact(spoken.substring(m.start(1), m.end(1)));
            String who = (spoken.substring(0, m.start(1)) + " " + spoken.substring(m.end(1))).replaceAll("\\s+", " ").strip();
            String about = who.isEmpty() ? "" : " " + who;
            var options = new ArrayList<ChoiceOption>(List.of(new ChoiceOption("💸 Chi " + amount + about, "chi" + about + " " + amount), new ChoiceOption("💰 Thu " + amount + about, "thu " + amount + about)));
            if (who.matches("(?U)(?:(?:anh|chị|em|cô|chú|bác|bạn) )?\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)?")) {
                options.add(new ChoiceOption(who + " mượn mình " + amount, who + " mượn tôi " + amount));
                options.add(new ChoiceOption("Mình mượn " + who + " " + amount, "tôi nợ " + who + " " + amount));
            }
            String question = reply.text();
            var recent = conversationMemoryService.recent(account);
            // Vừa ghi một khoản rồi nhắn số trơn: có thể là đang sửa khoản đó
            if (who.isEmpty() && "S".equals(recent.last()) && recent.entry() != null) {
                var last = expenseEntryService.latest(uid, 20).stream().filter(e -> e.id() == recent.entry()).findFirst();
                if (last.isPresent()) {
                    String fixed = EverydayText.money(spending.value(amount));
                    options.addFirst(new ChoiceOption("✏️ Sửa “" + last.get().label() + "” thành " + fixed, "sửa khoản #" + last.get().id() + " " + spending.value(amount) + "đ"));
                    question = "Bạn muốn sửa “" + last.get().label() + "” thành " + fixed + ", hay ghi khoản mới? " + question;
                }
            }
            return ask(account, question, null, options.toArray(ChoiceOption[]::new));
        }
        if (reply.text().startsWith("Số tiền chưa có đơn vị")) {
            var m = Pattern.compile("^(.+) (\\d{1,3})$").matcher(spoken);
            if (!m.matches()) return reply;
            long n = Long.parseLong(m.group(2));
            return ask(account, reply.text(), null, new ChoiceOption(EverydayText.money(n * 1000), m.group(1) + " " + n + "k"), new ChoiceOption(EverydayText.money(n * 1_000_000), m.group(1) + " " + n + "tr"));
        }
        return reply;
    }

    @Override
    public OutgoingMessage propose(UserContext ctx, String text, ParseResult parsed) {
        return propose(ctx.user(), ctx.account().getId(), text, parsed);
    }

    @Override
    public OutgoingMessage propose(AppUser user, long account, String text, ParseResult parsed) {
        String plain = "Mình chưa đặt lịch. Muốn được nhắc, bạn nhắn “nhắc tôi mai 8h họp”. Muốn lưu thông tin, bạn nhắn “ghi: …”.";
        var now = time.nowIn(user.zone());
        String task = parsed.content() == null ? "" : parsed.content().strip();
        if (!parsed.ok() || task.length() < 2 || task.length() > 100 || text.strip().endsWith("?") || TimeWords.leftover(task).isPresent()
                || TimeWords.refusal(text, now.toLocalDate()).isPresent() || ExpenseCommandParser.moneyStatement(text) || ChatLanguage.sensitive(text)
                || ChatLanguage.fold(task).matches("(?:rieng|thi|la|bay gio|gio|luc|vao|co|cai|do|nay|kia|lich|hen|nhe|di|toi|den|ve|mai|ma|hom|roi|a|\\s)+")
                || TextNormalizer.lower(text).matches("(?U).*\\b(?:hôm qua|hôm kia|hom qua|đã|vừa|rồi|roi|không|khong|chưa|chua|đừng|nếu|giả sử)\\b.*"))
            return OutgoingMessage.of(plain);
        focus.put(account, FocusSlot.PROPOSED_REMINDER, new ProposedReminder(text.replaceFirst(EverydayText.F + "^(?:nhắc|nhac)(?: (?:tôi|mình|tui|toi|minh))? ", ""), task, parsed.recurrence() == null ? parsed.eventAt().toString() : null), time.now().getEpochSecond() + 300);
        return OutgoingMessage.of("Mình chưa đặt lịch. Nhắc bạn “" + task + "” "
                + (parsed.recurrence() == null ? "lúc " + VnFormat.when(parsed.eventAt(), now.toLocalDate()) : parsed.recurrence().describe())
                + (parsed.remindBefore() == null ? "" : ", nhắc trước " + VnFormat.duration((int) parsed.remindBefore().toMinutes()))
                + " nhé? Nhắn “ừ” để đặt. Nếu chỉ muốn lưu lại, nhắn “ghi: …”.");
    }
}
