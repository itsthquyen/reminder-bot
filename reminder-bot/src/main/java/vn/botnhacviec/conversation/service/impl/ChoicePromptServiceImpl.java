package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ChoicePromptMessages;
import vn.botnhacviec.conversation.constants.ChoicePromptPatterns;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.ChoiceList;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.ProposedReminder;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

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
        String token = Long.toString(ThreadLocalRandom.current().nextLong(1L << 40), 36);
        focus.put(account, FocusSlot.CHOICES, new ChoiceList(token, List.of(options), template), time.now().getEpochSecond() + TalkTimeouts.CHOICE_SECONDS);
        var rows = new ArrayList<List<OutgoingMessage.Button>>();
        for (int i = 0; i < options.length; i++) rows.add(List.of(new OutgoingMessage.Button(options[i].label()
                .length() > ConversationLimits.MAX_BUTTON_LABEL
                ? options[i].label().substring(0, ConversationLimits.MAX_BUTTON_LABEL - 1) + "…"
                : options[i].label(), "opt:" + token + ":" + i)));
        return new OutgoingMessage(ChoicePromptMessages.BAM_CHON_HOAC_NHAN_SO.formatted(question, options.length), rows);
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
        boolean late = now.getHour() >= ConversationLimits.EVENING_HOUR;
        return ask(account, ChoicePromptMessages.BAN_MUON_MINH_NHAC_LUC.formatted(task), null,
                new ChoiceOption(ChoicePromptMessages.ASK_TIME_TEXT_30_PHUT_NUA, ChoicePromptMessages.NHAC_TOI_30_PHUT_NUA.formatted(task)),
                late ? new ChoiceOption(ChoicePromptMessages.SANG_MAI_08_00, ChoicePromptMessages.NHAC_TOI_SANG_MAI.formatted(task))
                        : new ChoiceOption(ChoicePromptMessages.TOI_NAY_20_00, ChoicePromptMessages.NHAC_TOI_HOM_NAY.formatted(task)),
                late ? new ChoiceOption(ChoicePromptMessages.TOI_MAI_20_00, ChoicePromptMessages.NHAC_TOI_MAI.formatted(task))
                        : new ChoiceOption(ChoicePromptMessages.SANG_MAI_08_00, ChoicePromptMessages.NHAC_TOI_SANG_MAI.formatted(task)));
    }

    @Override
    public OutgoingMessage unsure(long account, String text, boolean question, OutgoingMessage plain) {
        String s = text.strip();
        if (s.length() < 3 || s.length() > ConversationLimits.MAX_UNSURE_TEXT || s.startsWith("/") || ChatLanguage.sensitive(s)
                || !ChoicePromptPatterns.UNSURE_PATTERN_2.matcher(s).matches()) return plain;
        if (question) return ask(account, ChoicePromptMessages.MINH_KHONG_THAY_BAN_LUU, null,
                new ChoiceOption(ChoicePromptMessages.LICH_SAP_TOI, "/list"),
                        new ChoiceOption(ChoicePromptMessages.CHI_TIEU_HOM_NAY, ChoicePromptMessages.TONG_CHI_HOM_NAY),
                        new ChoiceOption(ChoicePromptMessages.GHI_CHU_DA_LUU, "/ghichu"));
        return ask(account, ChoicePromptMessages.MINH_CHUA_THAY_THOI_GIAN.formatted((s.length() > ConversationLimits.MAX_QUOTE
                ? s.substring(0, ConversationLimits.MAX_QUOTE - 1) + "…" : s)), null,
                new ChoiceOption(ChoicePromptMessages.NHAC_MINH_VIEC_NAY, ChoicePromptMessages.NHAC_TOI.formatted(s)),
                        new ChoiceOption(ChoicePromptMessages.LUU_THANH_GHI_CHU, "ghi: " + s),
                        new ChoiceOption(ChoicePromptMessages.TIM_TRONG_GHI_CHU, "/tim " + s));
    }

    @Override
    public OutgoingMessage choices(long uid, long account, String text, OutgoingMessage reply) {
        if (!reply.buttons().isEmpty()) return reply;
        String spoken = MoneyWords.expand(ChoicePromptPatterns.CHOICES_PATTERN.matcher(TextNormalizer.nfc(text).strip()).replaceFirst(""));
        if (reply.text().startsWith(ChoicePromptMessages.DAY_LA_TIEN_VAO_HAY)) {
            var m = ChoicePromptPatterns.CHOICES_PATTERN_2.matcher(ChatLanguage.fold(spoken));
            if (!m.find()) return reply;
            String amount = EverydayText.compact(spoken.substring(m.start(1), m.end(1)));
            String who = (spoken.substring(0, m.start(1)) + " " + spoken.substring(m.end(1))).replaceAll("\\s+", " ").strip();
            String about = who.isEmpty() ? "" : " " + who;
            var options = new ArrayList<ChoiceOption>(List.of(new ChoiceOption(ChoicePromptMessages.CHI.formatted(amount, about), "chi"
                    + about + " " + amount), new ChoiceOption(ChoicePromptMessages.THU.formatted(amount, about), "thu " + amount + about)));
            if (ChoicePromptPatterns.ANH_CHI_EM_CO.matcher(who).matches()) {
                options.add(new ChoiceOption(ChoicePromptMessages.MUON_MINH.formatted(who, amount), ChoicePromptMessages.MUON_TOI.formatted(who, amount)));
                options.add(new ChoiceOption(ChoicePromptMessages.MINH_MUON.formatted(who, amount), ChoicePromptMessages.TOI_NO.formatted(who, amount)));
            }
            String question = reply.text();
            var recent = conversationMemoryService.recent(account);
            // Vừa ghi một khoản rồi nhắn số trơn: có thể là đang sửa khoản đó
            if (who.isEmpty() && RecentKind.EXPENSE.equals(recent.last()) && recent.entry() != null) {
                var last = expenseEntryService.latest(uid, ConversationLimits.RECENT_ENTRIES).stream().filter(e -> e.id() == recent.entry()).findFirst();
                if (last.isPresent()) {
                    String fixed = EverydayText.money(spending.value(amount));
                    options.addFirst(new ChoiceOption(ChoicePromptMessages.SUA_THANH.formatted(last.get().label(), fixed),
                            ChoicePromptMessages.SUA_KHOAN.formatted(last.get().id(), spending.value(amount))));
                    question = ChoicePromptMessages.BAN_MUON_SUA_THANH_HAY.formatted(last.get().label(), fixed, question);
                }
            }
            return ask(account, question, null, options.toArray(ChoiceOption[]::new));
        }
        if (reply.text().startsWith(ChoicePromptMessages.SO_TIEN_CHUA_CO_DON)) {
            var m = ChoicePromptPatterns.CHOICES_PATTERN_3.matcher(spoken);
            if (!m.matches()) return reply;
            long n = Long.parseLong(m.group(2));
            return ask(account, reply.text(), null, new ChoiceOption(EverydayText.money(n * 1000), m.group(1) + " " + n + "k"),
                    new ChoiceOption(EverydayText.money(n * 1_000_000), m.group(1) + " " + n + "tr"));
        }
        return reply;
    }

    @Override
    public OutgoingMessage propose(UserContext ctx, String text, ParseResult parsed) {
        return propose(ctx.user(), ctx.account().getId(), text, parsed);
    }

    @Override
    public OutgoingMessage propose(AppUser user, long account, String text, ParseResult parsed) {
        String plain = ChoicePromptMessages.MINH_CHUA_DAT_LICH_MUON;
        var now = time.nowIn(user.zone());
        String task = parsed.content() == null ? "" : parsed.content().strip();
        if (!parsed.ok() || task.length() < 2 || task.length() > ConversationLimits.MAX_TASK || text.strip().endsWith("?")
                || TimeWords.leftover(task).isPresent()
                || TimeWords.refusal(text, now.toLocalDate()).isPresent() || ExpenseCommandParser.moneyStatement(text) || ChatLanguage.sensitive(text)
                || ChoicePromptPatterns.RIENG_THI_LA_BAY.matcher(ChatLanguage.fold(task)).matches()
                || ChoicePromptPatterns.HOM_QUA_KIA_DA.matcher(TextNormalizer.lower(text)).matches())
            return OutgoingMessage.of(plain);
        focus.put(account, FocusSlot.PROPOSED_REMINDER,
                new ProposedReminder(ChoicePromptPatterns.NHAC_TOI_MINH_TUI.matcher(text).replaceFirst(""), task,
                parsed.recurrence() == null ? parsed.eventAt().toString() : null), time.now().getEpochSecond()
                + TalkTimeouts.CONFIRMATION_SECONDS);
        return OutgoingMessage.of(ChoicePromptMessages.MINH_CHUA_DAT_LICH_NHAC.formatted(task,
                (parsed.recurrence() == null ? ChoicePromptMessages.LUC.formatted(VnFormat.when(parsed.eventAt(), now.toLocalDate()))
                : parsed.recurrence().describe()), (parsed.remindBefore() == null ? ""
                : ChoicePromptMessages.NHAC_TRUOC.formatted(VnFormat.duration((int) parsed.remindBefore().toMinutes())))));
    }

    @Override
    public boolean waiting(long account, String text) {
        var choices = focus.get(account, FocusSlot.CHOICES, ChoiceList.class);
        if (choices == null) return false;
        String said = ChatLanguage.fold(text).strip();
        return said.matches("[1-9]") || choices.items().stream().anyMatch(c -> ChatLanguage.fold(c.label()).endsWith(said));
    }
}
