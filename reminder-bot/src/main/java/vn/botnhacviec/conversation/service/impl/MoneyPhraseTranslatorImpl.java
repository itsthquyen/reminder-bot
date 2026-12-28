package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.constants.MoneyPhraseTranslatorCommands;
import vn.botnhacviec.conversation.constants.MoneyPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.MoneyPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.HeardPrice;
import vn.botnhacviec.conversation.dto.HeardPrices;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.dto.RecordedBatch;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.DebtPhraseTranslator;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class MoneyPhraseTranslatorImpl implements MoneyPhraseTranslator {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseEntryService expenseEntryService;
    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final ChoicePromptService choicePromptService;
    private final ConversationMemoryService conversationMemoryService;
    private final DebtPhraseTranslator debtPhraseTranslator;
    private final ReminderPhraseTranslator reminderPhraseTranslator;

    public MoneyPhraseTranslatorImpl(
            ExpenseConversationService spending, FinanceFocusService financeFocusService, ExpenseEntryService expenseEntryService,
            TimeProvider time,
            ConversationFocusService focus,
            ChoicePromptService choicePromptService,
            ConversationMemoryService conversationMemoryService,
            DebtPhraseTranslator debtPhraseTranslator,
            ReminderPhraseTranslator reminderPhraseTranslator) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseEntryService = expenseEntryService;
        this.time = time;
        this.focus = focus;
        this.choicePromptService = choicePromptService;
        this.conversationMemoryService = conversationMemoryService;
        this.debtPhraseTranslator = debtPhraseTranslator;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
    }

    @Override
    public String heardAs(String raw, LocalDate today) {
        String s = MoneyPhraseTranslatorPatterns.HEARD_AS_PATTERN.matcher(MoneyPhraseTranslatorPatterns.HEARD_AS_PATTERN_2.matcher(TextNormalizer.nfc(raw).strip()).replaceAll(" ")).replaceFirst("");
        if (s.contains("\n") || s.contains("?") || s.startsWith("/")) return s;
        s = MoneyPhraseTranslatorPatterns.CORRECTED.matcher(MoneyPhraseTranslatorPatterns.FILLER.matcher(s).replaceAll("")).replaceAll("").strip();
        s = EverydayTextPatterns.TAIL.matcher(EverydayTextPatterns.HEAD.matcher(s).replaceFirst("")).replaceFirst("").strip();
        var step = reminderPhraseTranslator.reminderCreation(s, ChatLanguage.fold(s), TextNormalizer.lower(s), today);
        if (step != null && step.text() != null) return step.text();
        String money = MoneyWords.expand(s);
        if (!MoneyMention.has(ChatLanguage.fold(money))) return s;
        var parts = items(money, ChatLanguage.fold(money));
        return parts == null || parts.text() == null ? money : parts.text();
    }

    /** Số tiền không có dấu phẩy: "thu 2,5tr" từng bị hiểu nhầm thành thứ Hai. */
    private String plain(String amount) {
        long v = spending.value(EverydayText.compact(amount));
        return v <= 0 ? EverydayText.compact(amount) : v % 1000 == 0 ? v / 1000 + "k" : v + "đ";
    }

    @Override
    public PhraseStep moneyEdits(AppUser user, long account, String s, String f, LocalDate today, boolean question) {
        // “Khoản nợ sửa lại 250k” là chuyện nợ, không phải khoản chi vừa ghi
        if (DebtFollowUpResolverPatterns.THE_DEBT.matcher(s).lookingAt()) return null;
        long uid = user.getId();
        if (financeFocusService.awaiting(uid, account) && MoneyPhraseTranslatorPatterns.BI_TRUNG_ROI_GHI.matcher(f).matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.HUY);
        // Đang chờ xác nhận thì mọi câu hủy, đồng ý, bổ sung thuộc về thao tác đó.
        if (question || MoneyPhraseTranslatorPatterns.NHAC_BAO_NHIEU_NGAN.matcher(f).matches() || financeFocusService.awaiting(uid, account)) return null;
        var recent = conversationMemoryService.recent(account);
        String spoken = MoneyWords.expand(s), g = ChatLanguage.fold(spoken);
        if (RecentKind.DEBT.equals(recent.last())) {
            var fix = MoneyPhraseTranslatorPatterns.UA_NHAM_GHI_QUEN.matcher(g);
            var last = financeFocusService.lastBalance(uid, account);
            if (fix.matches() && last.isPresent() && !financeFocusService.lastDebtWasPayment(uid, account)) return PhraseStep.as((last.get().receivable() ? MoneyPhraseTranslatorCommands.NO_TOI.formatted(last.get().name()) : MoneyPhraseTranslatorCommands.TOI_NO.formatted(last.get().name())) + EverydayText.compact(spoken.substring(fix.start(1), fix.end(1))));
        }
        var latest = expenseEntryService.latest(uid, ConversationLimits.RECENT_ENTRIES);
        if (latest.isEmpty()) return null;
        var current = RecentKind.EXPENSE.equals(recent.last()) ? latest.stream().filter(e -> e.id() == Objects.requireNonNullElse(recent.entry(), 0L)).findFirst().orElse(null) : null;
        // Nêu tên khoản: "sửa khoản ăn trưa thành 70k", "xăng là 90k", "xóa khoản ăn trưa"
        var named = MoneyPhraseTranslatorPatterns.SUA_DOI_LAI_KHOAN.matcher(g);
        if (named.matches()) {
            int a = named.group(1) != null ? 1 : 3;
            var hit = EverydayText.byLabel(latest, named.group(a));
            if (hit != null) return PhraseStep.as(MoneyPhraseTranslatorCommands.SUA_KHOAN.formatted(hit.id(), EverydayText.compact(spoken.substring(named.start(a + 1), named.end(a + 1)))));
        }
        named = MoneyPhraseTranslatorPatterns.XOA_BO_HUY_GIUP.matcher(f);
        if (named.matches() && !MoneyPhraseTranslatorPatterns.NAY_DO_KIA_VUA.matcher(named.group(1)).matches()) {
            var hit = EverydayText.byLabel(latest, named.group(1));
            if (hit != null) {
                focus.put(account, FocusSlot.RECENT_ITEM, new RecentItem(recent.reminder(), hit.id(), recent.note(), RecentKind.EXPENSE, time.now().getEpochSecond()), time.now().getEpochSecond() + TalkTimeouts.RECENT_ITEM_SECONDS);
                return PhraseStep.as(MoneyPhraseTranslatorCommands.XOA_KHOAN.formatted(hit.id()));
            }
        }
        // "thịt 85 mới đúng": nêu tên khoản và số tiền đúng
        named = MoneyPhraseTranslatorPatterns.UA_OI_UH_THOI.matcher(g);
        if (named.matches()) {
            var hit = EverydayText.byLabel(latest, named.group(1));
            String value = EverydayText.compact(spoken.substring(named.start(2), named.end(2)));
            if (MoneyPhraseTranslatorPatterns.MONEY_EDITS_PATTERN.matcher(value).matches() && hit != null) value = hit.amount() % 1000 == 0 && hit.amount() < 1_000_000 ? value + "k" : null;
            if (hit != null && value != null && (MoneyPhraseTranslatorPatterns.MONEY_EDITS_PATTERN_2.matcher(value).matches() || value.length() > 3)) return PhraseStep.as(MoneyPhraseTranslatorCommands.SUA_KHOAN.formatted(hit.id(), value));
        }
        var batch = focus.get(account, FocusSlot.RECORDED_BATCH, RecordedBatch.class);
        var together = batch == null ? List.<EntryView>of() : latest.stream().filter(e -> batch.ids().contains(e.id())).sorted(Comparator.comparingLong(EntryView::id)).toList();
        var all = MoneyPhraseTranslatorPatterns.CHUYEN_DOI_CA_TAT.matcher(f);
        if (all.matches() && together.size() > 1) {
            var day = EverydayText.pastDay(all.group(1), today);
            if (day == null) return PhraseStep.say(MoneyPhraseTranslatorMessages.NGAY_CHI_KHONG_HOP_LE);
            together.forEach(e -> expenseEntryService.moveEntry(uid, e.id(), day));
            return PhraseStep.say(MoneyPhraseTranslatorMessages.DA_CHUYEN_KHOAN_SANG_NGAY.formatted(together.size(), EverydayText.DAY.format(day), EverydayText.labels(together)));
        }
        var one = MoneyPhraseTranslatorPatterns.KHOAN_TIEN_CAI_LA.matcher(f);
        if (one.matches() && EverydayText.byLabel(latest, one.group(1)) != null) {
            var day = EverydayText.pastDay(one.group(2), today);
            return PhraseStep.say(day == null ? MoneyPhraseTranslatorMessages.NGAY_CHI_KHONG_HOP_LE : expenseEntryService.moveEntry(uid, EverydayText.byLabel(latest, one.group(1)).id(), day));
        }
        if (together.size() > 1 && RecentKind.EXPENSE.equals(recent.last()) && (current == null || batch.ids().contains(current.id())) && MoneyPhraseTranslatorPatterns.MOVED.matcher(f).matches()) {
            String day = MoneyPhraseTranslatorPatterns.HOM_BUA_QUA_KIA.matcher(s.substring(MoneyPhraseTranslatorPatterns.MOVED.matcher(f).replaceFirst("").length())).replaceFirst("$1");
            return PhraseStep.say(MoneyPhraseTranslatorMessages.BAN_VUA_LUU_KHOAN_CUNG.formatted(together.size(), EverydayText.labels(together), together.size(), day, together.getFirst().label(), day));
        }
        if (current == null) return null;
        String id = "#" + current.id();
        // Vẫn đang nói về khoản này thì dùng luồng sửa sẵn có, luôn cho xem trước. Đã đổi chủ đề thì gọi đúng mã.
        boolean live = financeFocusService.entryFocus(uid, account) == current.id();
        if (live && MoneyPhraseTranslatorPatterns.SUA_DOI_LAI_THANH.matcher(f).matches()) return null;
        // Số tiền mới
        var fix = MoneyPhraseTranslatorPatterns.UA_OI_UH_THOI_2.matcher(g);
        if (fix.matches() && !MoneyPhraseTranslatorPatterns.TR_TRIEU_NGHIN_NGAN.matcher(g).matches()) {
            String value = EverydayText.compact(spoken.substring(fix.start(1), fix.end(1)));
            if (MoneyPhraseTranslatorPatterns.MONEY_EDITS_PATTERN.matcher(value).matches()) value = current.amount() % 1000 == 0 && current.amount() < 1_000_000 ? value + "k" : null;
            if (value != null) return PhraseStep.as(live ? MoneyPhraseTranslatorCommands.SUA_THANH.formatted(value) : MoneyPhraseTranslatorCommands.SUA_KHOAN_2.formatted(id, value));
        }
        // Cộng thêm vào khoản
        var add = MoneyPhraseTranslatorPatterns.THEM_CONG_VAO_CHO.matcher(g);
        if (add.matches()) return PhraseStep.as((live ? MoneyPhraseTranslatorCommands.SUA_THANH_2 : MoneyPhraseTranslatorCommands.SUA_KHOAN_3.formatted(id)) + (current.amount() + spending.value(EverydayText.compact(spoken.substring(add.start(1), add.end(1))))) + "đ");
        // Ngày khác
        var move = MoneyPhraseTranslatorPatterns.MOVED.matcher(f);
        if (move.matches()) {
            LocalDate day = EverydayText.pastDay(move.group(1), today);
            if (day == null) return PhraseStep.say(MoneyPhraseTranslatorMessages.NGAY_CHI_KHONG_HOP_LE);
            if (live) return PhraseStep.as(MoneyPhraseTranslatorCommands.KHOAN_NAY_LA.formatted((move.group(1).equals(ConversationWords.HOM_QUA) || move.group(1).equals(ConversationWords.BUA_QUA) ? MoneyPhraseTranslatorMessages.HOM_QUA : EverydayText.DAY.format(day))));
            return PhraseStep.say(expenseEntryService.moveEntry(uid, current.id(), day));
        }
        if (MoneyPhraseTranslatorPatterns.CAI_KHOAN_NAY_DO.matcher(f).matches()) return PhraseStep.say(expenseEntryService.flipEntry(uid, current.id(), true));
        if (MoneyPhraseTranslatorPatterns.CAI_KHOAN_NAY_DO_2.matcher(f).matches()) return PhraseStep.say(expenseEntryService.flipEntry(uid, current.id(), false));
        var tag = MoneyPhraseTranslatorPatterns.CAI_KHOAN_NAY_DO_3.matcher(f);
        if (tag.matches()) {
            String category = spending.exactCategory(tag.group(1));
            if (category != null && live) return PhraseStep.as(MoneyPhraseTranslatorCommands.KHOAN_NAY_LA.formatted(category));
            if (category != null) return PhraseStep.say(expenseEntryService.tagEntry(uid, current.id(), category));
        }
        var rename = MoneyPhraseTranslatorPatterns.DOI_SUA_TEN_NOI.matcher(f);
        if (rename.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.SUA_KHOAN_THANH.formatted(id, s.substring(rename.start(1))));
        if (MoneyPhraseTranslatorPatterns.UA_GHI_NHAM_ROI.matcher(f).matches())
            return PhraseStep.as(MoneyPhraseTranslatorCommands.XOA_KHOAN_2.formatted(id));
        return null;
    }

    // ------------------------------------------------------------------ giá vừa nghe

    private void heard(long account, String spoken, String g) {
        var m = MoneyPhraseTranslatorPatterns.HEARD_PATTERN.matcher(g);
        if (!m.find()) return;
        String label = MoneyPhraseTranslatorPatterns.HEARD_PATTERN_2.matcher(MoneyPhraseTranslatorPatterns.DANG_DO_NAY_KIA.matcher(spoken.substring(0, m.start(1))).replaceAll(" ")).replaceAll(" ").replaceAll("\\s+", " ").strip();
        if (label.length() < 2 || label.length() > ConversationLimits.MAX_PRICE_LABEL) return;
        var old = focus.get(account, FocusSlot.HEARD_PRICES, HeardPrices.class);
        var items = new ArrayList<HeardPrice>(old == null ? List.of() : old.items());
        items.addFirst(new HeardPrice(label, EverydayText.compact(spoken.substring(m.start(1), m.end(1)))));
        focus.put(account, FocusSlot.HEARD_PRICES, new HeardPrices(List.copyOf(items.subList(0, Math.min(ConversationLimits.HEARD_PRICES, items.size())))), time.now().getEpochSecond() + TalkTimeouts.CONTEXT_SECONDS);
    }

    @Override
    public PhraseStep bought(long account, String s, String f) {
        var buying = focus.get(account, FocusSlot.BUYING_ITEM, HeardPrice.class);
        if (buying != null) {
            focus.clear(account, FocusSlot.BUYING_ITEM);
            if (MoneyPhraseTranslatorPatterns.DUNG_ROI_THE_PHAI.matcher(f).matches()) return PhraseStep.as("mua " + buying.label() + " " + buying.amount());
            String spoken = MoneyWords.expand(s);
            var other = MoneyPhraseTranslatorPatterns.KHONG_LA_CO_CHI.matcher(ChatLanguage.fold(spoken));
            if (other.matches()) return PhraseStep.as("mua " + buying.label() + " " + EverydayText.compact(spoken.substring(other.start(1), other.end(1))));
        }
        var m = MoneyPhraseTranslatorPatterns.CUNG_VUA_MOI_DA.matcher(f);
        if (!m.matches() || MoneyMention.has(f)) return null;
        var prices = focus.get(account, FocusSlot.HEARD_PRICES, HeardPrices.class);
        if (prices == null) return null;
        var words = Set.of(m.group(1).split(" ").length > 6 ? new String[]{} : Arrays.stream(m.group(1).split(" ")).distinct().toArray(String[]::new));
        for (var p : prices.items()) {
            if (Arrays.stream(ChatLanguage.fold(p.label()).split(" ")).noneMatch(w -> w.length() > 1 && !MoneyPhraseTranslatorPatterns.CAI_CON_CHIEC.matcher(w).matches() && words.contains(w))) continue;
            var item = new HeardPrice(s.substring(m.start(1), m.end(1)), p.amount());
            focus.put(account, FocusSlot.BUYING_ITEM, item, time.now().getEpochSecond() + TalkTimeouts.CONFIRMATION_SECONDS);
            return PhraseStep.say(MoneyPhraseTranslatorMessages.BAN_MUA_VOI_GIA_PHAI.formatted(item.label(), EverydayText.money(spending.value(p.amount()))));
        }
        return null;
    }

    @Override
    public PhraseStep money(long uid, long account, String s, String f, String low, boolean question, LocalDate today) {
        if (MoneyPhraseTranslatorPatterns.NHAC_BAO_THUC_GHI.matcher(f).matches() || question) return null;
        var weekday = MoneyPhraseTranslatorPatterns.PAST_WEEKDAY.matcher(s);
        if (weekday.find()) {
            int d = weekday.group(3) != null ? 7 : weekday.group(2) != null ? Integer.parseInt(weekday.group(2)) - 1 : weekday.group(1).matches("\\d") ? Integer.parseInt(weekday.group(1)) - 1
                    : List.of("hai", "ba", MoneyPhraseTranslatorMessages.TU, MoneyPhraseTranslatorMessages.NAM, MoneyPhraseTranslatorMessages.SAU, MoneyPhraseTranslatorMessages.BAY).indexOf(TextNormalizer.lower(weekday.group(1))) + 1;
            var day = today.with(TemporalAdjusters.previous(DayOfWeek.of(d)));
            if (MoneyPhraseTranslatorPatterns.TUAN_TRUOC_ROI.matcher(TextNormalizer.lower(weekday.group())).matches()) day = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1).plusDays(d - 1);
            s = (s.substring(0, weekday.start()) + day.format(DateTimeFormatter.ofPattern("d/M/yyyy")) + s.substring(weekday.end())).strip();
            f = ChatLanguage.fold(s);
            low = TextNormalizer.lower(s);
        }
        String original = s;
        // "ngày 20 đóng tiền": bỏ dấu thì "đóng" trùng "đồng", từng bị ghi thành 20 đồng
        s = MoneyPhraseTranslatorPatterns.DONG.matcher(s).replaceAll(MoneyPhraseTranslatorMessages.NOP);
        String spoken = MoneyWords.expand(s), g = ChatLanguage.fold(spoken);
        var onDay = MoneyPhraseTranslatorPatterns.NGAY_HOM_THANG_NGHIN.matcher(spoken);
        if (MoneyMention.has(g) && onDay.find() && !MoneyPhraseTranslatorPatterns.MOI_THANG_HANG_NGAY.matcher(g).matches()) {
            int d = Integer.parseInt(onDay.group(1));
            if (d >= 1 && d <= today.getDayOfMonth()) {
                spoken = spoken.substring(0, onDay.start()) + d + "/" + today.getMonthValue() + spoken.substring(onDay.end());
                g = ChatLanguage.fold(spoken);
            } else if (d <= 31)
                return PhraseStep.say(MoneyPhraseTranslatorMessages.NGAY_THANG_NAY_CHUA_TOI.formatted(d, d, today.minusMonths(1).getMonthValue(), d));
        }
        // Ngày chi mơ hồ: ghi vào hôm nay là sai, nên hỏi lại
        if (MoneyMention.has(g) && MoneyPhraseTranslatorPatterns.CUOI_TUAN_TRUOC_ROI.matcher(low).matches()
                && !MoneyPhraseTranslatorPatterns.NO_VAY_MUON_LUONG.matcher(g).matches())
{
            var vague = MoneyPhraseTranslatorPatterns.CUOI_TUAN_TRUOC_ROI_2.matcher(s);
            String template = vague.find() ? "{} " + (s.substring(0, vague.start()) + " " + s.substring(vague.end())).replaceAll("\\s+", " ").strip() : "{} " + s;
            var saturday = today.with(TemporalAdjusters.previous(DayOfWeek.MONDAY)).minusDays(2);
            if (today.getDayOfWeek() == DayOfWeek.MONDAY) saturday = today.minusDays(2);
            boolean weekend = low.contains(MoneyPhraseTranslatorMessages.CUOI_TUAN);
            LocalDate a = weekend ? saturday : today.minusDays(1), b = weekend ? saturday.plusDays(1) : today.minusDays(2);
            var short_ = DateTimeFormatter.ofPattern("d/M");
            return new PhraseStep(null, choicePromptService.ask(account, MoneyPhraseTranslatorMessages.KHOAN_NAY_LA_NGAY_NAO, template,
                    new ChoiceOption(VnFormat.dayName(a.getDayOfWeek()) + " " + a.format(short_), template.replace("{}", a.format(short_))),
                    new ChoiceOption(VnFormat.dayName(b.getDayOfWeek()) + " " + b.format(short_), template.replace("{}", b.format(short_)))));
        }
        boolean has = MoneyMention.has(g);
        var slang = MoneyPhraseTranslatorPatterns.CANH_THOI_ROI.matcher(low);
        if (!has && slang.matches())
            return PhraseStep.say(MoneyPhraseTranslatorMessages.LA_BAO_NHIEU_TIEN_TU.formatted(slang.group(1), s.substring(0, slang.start(1)).strip()));
        if (!has && MoneyPhraseTranslatorPatterns.CA_PHE_CAFE_CF.matcher(f).matches()) return PhraseStep.as("mua " + s);
        if (!has) return spoken.equals(original) ? debtPhraseTranslator.debtWithoutAmount(uid, account, s, f) : PhraseStep.as(spoken);
        spoken = MoneyPhraseTranslatorPatterns.TR_TRIEU_NGHIN_THANG.matcher(spoken).replaceFirst("$1");
        g = ChatLanguage.fold(spoken);
        // "nó mua xe 200k": bỏ dấu thì "nó" trùng "nợ", từng bị ghi thành khoản nợ
        if (MoneyPhraseTranslatorPatterns.NO_HAN_ONG_BA.matcher(low).matches()) return PhraseStep.say(MoneyPhraseTranslatorMessages.MINH_CHUA_RO_LA_AI.formatted(low.split(" ")[0]));
        // Không ai chi 20 đồng: thường là 20 nghìn nói tắt, hoặc con số không phải tiền
        var coins = MoneyPhraseTranslatorPatterns.DONG_2.matcher(g);
        if (coins.find() && Integer.parseInt(coins.group(1)) < 500)
            return PhraseStep.say(MoneyPhraseTranslatorMessages.BAN_MUON_NOI_DONG_HAY.formatted(coins.group(1), coins.group(1), coins.group(1)));
        if (EverydayTextPatterns.MEASURE.matcher(low).matches()) return PhraseStep.say(MoneyPhraseTranslatorMessages.CON_SO_NAY_CO_VE);
        if (EverydayTextPatterns.DIALECT_QUESTION.matcher(low).matches()) return PhraseStep.say(MoneyPhraseTranslatorMessages.MINH_HIEU_DAY_LA_CAU);
        if (EverydayTextPatterns.NOT_MINE.matcher(low).matches() || EverydayTextPatterns.NAMED_OTHER.matcher(s).matches()) {
            heard(account, spoken, g);
            return PhraseStep.say(MoneyPhraseTranslatorMessages.CAU_NAY_CO_VE_KHONG);
        }
        // "tháng 11 nộp thuế 500k": tháng khác tháng này thì chưa rõ ngày
        var month = MoneyPhraseTranslatorPatterns.THANG.matcher(g);
        if (month.matches() && Integer.parseInt(month.group(1)) != today.getMonthValue())
            return PhraseStep.say(MoneyPhraseTranslatorMessages.KHOAN_NAY_LA_NGAY_NAO_2.formatted(month.group(1)));
        // "sửa điện thoại 300k" là đi sửa đồ, không phải sửa khoản đã ghi
        var repair = MoneyPhraseTranslatorPatterns.SUA_THANH_KHOAN_LAI.matcher(g);
        if (repair.matches() && low.startsWith(MoneyPhraseTranslatorMessages.SUA) && EverydayText.byLabel(expenseEntryService.latest(uid, ConversationLimits.OLDER_ENTRIES), repair.group(1)) == null) return PhraseStep.as("chi " + spoken);
        PhraseStep step = debtPhraseTranslator.debts(uid, spoken, g);
        if (step == null) step = debtPhraseTranslator.splits(spoken, g);
        if (step == null) step = budgetsAndWallets(uid, account, spoken, g);
        if (step == null) step = priced(spoken, g);
        if (step == null) step = income(uid, spoken, g);
        if (step == null) step = items(spoken, g);
        if (step != null) return step;
        // Câu chi tiền mở đầu bằng từ của sổ cá nhân ("sinh nhật bạn hết 800k") phải vào sổ chi
        if (MoneyPhraseTranslatorPatterns.SINH_NHAT_DU_AN.matcher(g).matches()) return PhraseStep.as("chi " + spoken);
        return spoken.equals(original) ? null : PhraseStep.as(spoken);
    }

    private PhraseStep budgetsAndWallets(long uid, long account, String s, String g) {
        String category = spending.categoryIn(g);
        var m = MoneyPhraseTranslatorPatterns.THANG_NAY_MOI_HANG.matcher(g);
        boolean cap = MoneyPhraseTranslatorPatterns.TOI_DA_KHONG_QUA.matcher(g).matches() || MoneyPhraseTranslatorPatterns.THANG_NAY_MOI_HANG_2.matcher(g).matches();
        if (cap && m.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.DAT_NGAN_SACH.formatted((category == null ? MoneyPhraseTranslatorMessages.TAT_CA : category), EverydayText.compact(s.substring(m.start(1), m.end(1)))));
        m = MoneyPhraseTranslatorPatterns.DAT_HAN_MUC_NGAN.matcher(g);
        if (m.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.DAT_NGAN_SACH.formatted(s.substring(m.start(1), m.end(1)), EverydayText.compact(s.substring(m.start(2), m.end(2)))));
        m = MoneyPhraseTranslatorPatterns.NANG_TANG_GIAM_HA.matcher(g);
        String focused = financeFocusService.budgetFocus(uid, account);
        if (m.matches() && focused != null) return PhraseStep.as(MoneyPhraseTranslatorCommands.DAT_NGAN_SACH.formatted(focused, EverydayText.compact(s.substring(m.start(1), m.end(1)))));
        m = MoneyPhraseTranslatorPatterns.TAO_MO_THEM_VI.matcher(g);
        if (m.matches()) return PhraseStep.as(s.substring(0, m.end(1)) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        m = MoneyPhraseTranslatorPatterns.RUT_CHUYEN_NAP_TU.matcher(g);
        if (m.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.CHUYEN_TU_VI_SANG.formatted(EverydayText.compact(s.substring(m.start(1), m.end(1))), s.substring(m.start(2), m.end(2)), s.substring(m.start(3))));
        for (String wallet : spending.walletNames(uid)) {
            var out = MoneyPhraseTranslatorPatterns.moveOut(ChatLanguage.fold(wallet)).matcher(g);
            if (out.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.CHUYEN_TU_VI_SANG.formatted(EverydayText.compact(s.substring(out.start(1), out.end(1))), wallet, s.substring(out.start(2))));
            var by = MoneyPhraseTranslatorPatterns.paidWith(ChatLanguage.fold(wallet)).matcher(g);
            if (by.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.TU_VI.formatted(s.substring(0, by.end(1)), wallet));
        }
        return null;
    }

    /** "3 cái áo mỗi cái 150k", "2 vé xem phim 90k một vé": tính ra tổng. */
    private PhraseStep priced(String s, String g) {
        var m = MoneyPhraseTranslatorPatterns.MOI_CAI_CHIEC_VE.matcher(g);
        if (!m.matches()) return null;
        int o = m.group(2) != null ? 0 : 4;
        long count = Long.parseLong(m.group(o + 2)), each = spending.value(EverydayText.compact(s.substring(m.start(o + 4), m.end(o + 4))));
        if (count < 2 || each <= 0) return null;
        String verb = s.substring(m.start(o + 1), m.end(o + 1)).strip();
        return PhraseStep.as((verb.isEmpty() ? "mua" : verb) + " " + s.substring(m.start(o + 3), m.end(o + 3)) + " " + count * each + "đ");
    }

    private PhraseStep income(long uid, String s, String g) {
        var m = MoneyPhraseTranslatorPatterns.ME_BO_BA_CHA.matcher(g);
        if (m.matches() && !MoneyPhraseTranslatorPatterns.MUON_VAY.matcher(g).matches()) return PhraseStep.as("thu " + plain(s.substring(m.start(1), m.end(1))) + " " + s.substring(0, m.start(1)).strip());
        m = MoneyPhraseTranslatorPatterns.VUA_MOI_DA_THU.matcher(g);
        if (m.matches() && !MoneyPhraseTranslatorPatterns.NO.matcher(m.group(1)).matches() && MoneyPhraseTranslatorPatterns.VUA_MOI_DA_THU_2.matcher(s).matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.THU_TIEN.formatted(plain(s.substring(m.start(2), m.end(2))), s.substring(m.start(1), m.end(1))));
        m = MoneyPhraseTranslatorPatterns.CONG_TY_SEP_BEN.matcher(g);
        if (m.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.THU_TIEN.formatted(plain(s.substring(m.start(2), m.end(2))), s.substring(m.start(1), m.end(1))));
        m = MoneyPhraseTranslatorPatterns.DUOC_HOAN_TIEN.matcher(g);
        if (m.matches() && EverydayText.byLabel(expenseEntryService.latest(uid, ConversationLimits.OLDER_ENTRIES), m.group(1)) == null) return PhraseStep.as(MoneyPhraseTranslatorCommands.THU_HOAN_TIEN.formatted(plain(s.substring(m.start(2), m.end(2))), s.substring(m.start(1), m.end(1))));
        return null;
    }

    /** "mua rau 15k thịt 80k trứng 35k": mỗi số tiền một dòng để bot hiện bản xem trước. */
    private PhraseStep items(String s, String g) {
        var whole = MoneyPhraseTranslatorPatterns.HET_GOM_BAO_TRONG.matcher(g);
        if (whole.matches()) return PhraseStep.as(MoneyPhraseTranslatorCommands.TONG_GOM.formatted(EverydayText.compact(s.substring(whole.start(2), whole.end(2))), s.substring(whole.start(3))));
        var amounts = MoneyPhraseTranslatorPatterns.HEARD_PATTERN.matcher(g);
        int n = 0;
        while (amounts.find()) n++;
        if (n < 2 || MoneyPhraseTranslatorPatterns.GOM_TRONG_DO_BAO.matcher(g).matches()) return null;
        String body = s.contains(":") && !MoneyPhraseTranslatorPatterns.ITEMS_PATTERN.matcher(g.substring(0, g.indexOf(':'))).matches() ? s.substring(s.indexOf(':') + 1).strip() : s;
        var lines = new ArrayList<String>();
        var m = MoneyPhraseTranslatorPatterns.PIECE.matcher(ChatLanguage.fold(body));
        int end = 0;
        while (m.find() && m.start() == end) {
            String label = MoneyPhraseTranslatorPatterns.VA_VOI_ROI_CONG.matcher(body.substring(m.start(1), m.end(1))).replaceFirst("").replaceFirst(":$", "").strip();
            if (!MoneyPhraseTranslatorPatterns.ITEMS_PATTERN_2.matcher(label).matches()) return null;
            lines.add((MoneyPhraseTranslatorPatterns.HOM_QUA_KIA_NAY.matcher(label).matches() ? "" : "chi ") + label + " " + EverydayText.compact(body.substring(m.start(2), m.end(2))));
            end = m.end();
        }
        return end < body.length() || lines.size() != n ? null : PhraseStep.as(String.join("\n", lines));
    }
}
