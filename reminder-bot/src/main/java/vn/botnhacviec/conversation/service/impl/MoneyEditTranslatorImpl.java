package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.MoneyEditTranslator;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.MoneyPhraseTranslatorCommands;
import vn.botnhacviec.conversation.constants.MoneyPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.MoneyPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecordedBatch;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.user.domain.AppUser;
import java.util.regex.Matcher;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class MoneyEditTranslatorImpl implements MoneyEditTranslator {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseEntryService expenseEntryService;
    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final ConversationMemoryService conversationMemoryService;

    public MoneyEditTranslatorImpl(ExpenseConversationService spending, FinanceFocusService financeFocusService,
            ExpenseEntryService expenseEntryService, TimeProvider time, ConversationFocusService focus,
            ConversationMemoryService conversationMemoryService) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseEntryService = expenseEntryService;
        this.time = time;
        this.focus = focus;
        this.conversationMemoryService = conversationMemoryService;
    }

    @Override
    public PhraseStep moneyEdits(AppUser user, long account, String s, String f, LocalDate today, boolean question) {
        return Decision.firstOf(new MoneyEdit(user, account, s, f, today, question), null,
                this::canEdit, this::byName, this::rightAmount, this::moveTogether, this::newAmount, this::changeDetails);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class MoneyEdit {
        private final AppUser user;
        private final long account;
        private final String s;
        private final String f;
        private final LocalDate today;
        private final boolean question;
        private long uid;
        private RecentItem recent;
        private String spoken;
        private String g;
        private List<EntryView> latest;
        private EntryView current;
        private Matcher named;
        private String id;
        private boolean live;

        private MoneyEdit(AppUser user, long account, String s, String f, LocalDate today, boolean question) {
            this.user = user;
            this.account = account;
            this.s = s;
            this.f = f;
            this.today = today;
            this.question = question;
        }
    }

    /** Đang chờ xác nhận hoặc là chuyện nợ thì nhường. */
    private Decision<PhraseStep> canEdit(MoneyEdit turn) {
        // “Khoản nợ sửa lại 250k” là chuyện nợ, không phải khoản chi vừa ghi
        if (DebtFollowUpResolverPatterns.THE_DEBT.matcher(turn.s).lookingAt()) return Decision.of(null);
        turn.uid = turn.user.getId();
        if (financeFocusService.awaiting(turn.uid, turn.account)
                && MoneyPhraseTranslatorPatterns.BI_TRUNG_ROI_GHI.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.HUY));
        // Đang chờ xác nhận thì mọi câu hủy, đồng ý, bổ sung thuộc về thao tác đó.
        if (turn.question || MoneyPhraseTranslatorPatterns.NHAC_BAO_NHIEU_NGAN.matcher(turn.f).matches()
                || financeFocusService.awaiting(turn.uid, turn.account)) return Decision.of(null);
        turn.recent = conversationMemoryService.recent(turn.account);
        turn.spoken = MoneyWords.expand(turn.s);
        turn.g = ChatLanguage.fold(turn.spoken);
        if (RecentKind.DEBT.equals(turn.recent.last())) {
            var fix = MoneyPhraseTranslatorPatterns.UA_NHAM_GHI_QUEN.matcher(turn.g);
            var last = financeFocusService.lastBalance(turn.uid, turn.account);
            if (fix.matches() && last.isPresent() && !financeFocusService.lastDebtWasPayment(turn.uid,
                    turn.account)) return Decision.of(PhraseStep.as((last.get().receivable()
                    ? MoneyPhraseTranslatorCommands.NO_TOI.formatted(last.get().name())
                    : MoneyPhraseTranslatorCommands.TOI_NO.formatted(last.get().name()))
                    + EverydayText.compact(turn.spoken.substring(fix.start(1), fix.end(1)))));
        }
        return Decision.next();
    }

    /** Nêu tên khoản: "sửa khoản ăn trưa thành 70k", "xóa khoản ăn trưa". */
    private Decision<PhraseStep> byName(MoneyEdit turn) {
        turn.latest = expenseEntryService.latest(turn.uid, ConversationLimits.RECENT_ENTRIES);
        if (turn.latest.isEmpty()) return Decision.of(null);
        turn.current = RecentKind.EXPENSE.equals(turn.recent.last())
                ? turn.latest.stream().filter(e -> e.id() == Objects.requireNonNullElse(turn.recent.entry(), 0L)).findFirst().orElse(null)
                : null;
        // Nêu tên khoản: "sửa khoản ăn trưa thành 70k", "xăng là 90k", "xóa khoản ăn trưa"
        turn.named = MoneyPhraseTranslatorPatterns.SUA_DOI_LAI_KHOAN.matcher(turn.g);
        if (turn.named.matches()) {
            int a = turn.named.group(1) != null ? 1 : 3;
            var hit = EverydayText.byLabel(turn.latest, turn.named.group(a));
            if (hit != null) return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.SUA_KHOAN.formatted(hit.id(),
                    EverydayText.compact(turn.spoken.substring(turn.named.start(a + 1), turn.named.end(a + 1))))));
        }
        turn.named = MoneyPhraseTranslatorPatterns.XOA_BO_HUY_GIUP.matcher(turn.f);
        if (turn.named.matches() && !MoneyPhraseTranslatorPatterns.NAY_DO_KIA_VUA.matcher(turn.named.group(1)).matches()) {
            var hit = EverydayText.byLabel(turn.latest, turn.named.group(1));
            if (hit != null) {
                focus.put(turn.account, FocusSlot.RECENT_ITEM,
                        new RecentItem(turn.recent.reminder(), hit.id(), turn.recent.note(), RecentKind.EXPENSE, time.now()
                        .getEpochSecond()), time.now().getEpochSecond() + TalkTimeouts.RECENT_ITEM_SECONDS);
                return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.XOA_KHOAN.formatted(hit.id())));
            }
        }
        return Decision.next();
    }

    /** "thịt 85 mới đúng": nêu tên khoản và số tiền đúng. */
    private Decision<PhraseStep> rightAmount(MoneyEdit turn) {
        // "thịt 85 mới đúng": nêu tên khoản và số tiền đúng
        turn.named = MoneyPhraseTranslatorPatterns.UA_OI_UH_THOI.matcher(turn.g);
        if (turn.named.matches()) {
            var hit = EverydayText.byLabel(turn.latest, turn.named.group(1));
            String value = EverydayText.compact(turn.spoken.substring(turn.named.start(2), turn.named.end(2)));
            if (MoneyPhraseTranslatorPatterns.MONEY_EDITS_PATTERN.matcher(value).matches() && hit != null) value = hit.amount() % 1000 == 0
                    && hit.amount() < 1_000_000 ? value + "k" : null;
            if (hit != null && value != null && (MoneyPhraseTranslatorPatterns.MONEY_EDITS_PATTERN_2.matcher(value).matches()
                    || value.length() > 3)) return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.SUA_KHOAN.formatted(hit.id(),
                    value)));
        }
        return Decision.next();
    }

    /** Nhiều khoản vừa ghi cùng lúc: chuyển ngày cả nhóm hoặc một khoản. */
    private Decision<PhraseStep> moveTogether(MoneyEdit turn) {
        var batch = focus.get(turn.account, FocusSlot.RECORDED_BATCH, RecordedBatch.class);
        var together = batch == null ? List.<EntryView>of()
                : turn.latest.stream().filter(e -> batch.ids().contains(e.id())).sorted(Comparator.comparingLong(EntryView::id)).toList();
        var all = MoneyPhraseTranslatorPatterns.CHUYEN_DOI_CA_TAT.matcher(turn.f);
        if (all.matches() && together.size() > 1) {
            var day = EverydayText.pastDay(all.group(1), turn.today);
            if (day == null) return Decision.of(PhraseStep.say(MoneyPhraseTranslatorMessages.NGAY_CHI_KHONG_HOP_LE));
            together.forEach(e -> expenseEntryService.moveEntry(turn.uid, e.id(), day));
            return Decision.of(PhraseStep.say(MoneyPhraseTranslatorMessages.DA_CHUYEN_KHOAN_SANG_NGAY.formatted(together.size(),
                    EverydayText.DAY.format(day), EverydayText.labels(together))));
        }
        var one = MoneyPhraseTranslatorPatterns.KHOAN_TIEN_CAI_LA.matcher(turn.f);
        if (one.matches() && EverydayText.byLabel(turn.latest, one.group(1)) != null) {
            var day = EverydayText.pastDay(one.group(2), turn.today);
            return Decision.of(PhraseStep.say(day == null ? MoneyPhraseTranslatorMessages.NGAY_CHI_KHONG_HOP_LE
                    : expenseEntryService.moveEntry(turn.uid, EverydayText.byLabel(turn.latest, one.group(1)).id(), day)));
        }
        if (together.size() > 1 && RecentKind.EXPENSE.equals(turn.recent.last())
                && (turn.current == null || batch.ids().contains(turn.current.id()))
                && MoneyPhraseTranslatorPatterns.MOVED.matcher(turn.f).matches()) {
            String day =
                    MoneyPhraseTranslatorPatterns.HOM_BUA_QUA_KIA.matcher(
                            turn.s.substring(MoneyPhraseTranslatorPatterns.MOVED.matcher(turn.f).replaceFirst("").length()))
                            .replaceFirst("$1");
            return Decision.of(PhraseStep.say(MoneyPhraseTranslatorMessages.BAN_VUA_LUU_KHOAN_CUNG.formatted(together.size(),
                    EverydayText.labels(together), together.size(), day, together.getFirst().label(), day)));
        }
        return Decision.next();
    }

    /** Số tiền mới hoặc cộng thêm vào khoản vừa ghi. */
    private Decision<PhraseStep> newAmount(MoneyEdit turn) {
        if (turn.current == null) return Decision.of(null);
        turn.id = "#" + turn.current.id();
        // Vẫn đang nói về khoản này thì dùng luồng sửa sẵn có, luôn cho xem trước. Đã đổi chủ đề thì gọi đúng mã.
        turn.live = financeFocusService.entryFocus(turn.uid, turn.account) == turn.current.id();
        if (turn.live && MoneyPhraseTranslatorPatterns.SUA_DOI_LAI_THANH.matcher(turn.f).matches()) return Decision.of(null);
        // Số tiền mới
        var fix = MoneyPhraseTranslatorPatterns.UA_OI_UH_THOI_2.matcher(turn.g);
        if (fix.matches() && !MoneyPhraseTranslatorPatterns.TR_TRIEU_NGHIN_NGAN.matcher(turn.g).matches()) {
            String value = EverydayText.compact(turn.spoken.substring(fix.start(1), fix.end(1)));
            if (MoneyPhraseTranslatorPatterns.MONEY_EDITS_PATTERN.matcher(value).matches()) value = turn.current.amount() % 1000 == 0
                    && turn.current.amount() < 1_000_000 ? value + "k" : null;
            if (value != null) return Decision.of(PhraseStep.as(turn.live ? MoneyPhraseTranslatorCommands.SUA_THANH.formatted(value)
                    : MoneyPhraseTranslatorCommands.SUA_KHOAN_2.formatted(turn.id, value)));
        }
        // Cộng thêm vào khoản
        var add = MoneyPhraseTranslatorPatterns.THEM_CONG_VAO_CHO.matcher(turn.g);
        if (add.matches()) return Decision.of(PhraseStep.as((turn.live ? MoneyPhraseTranslatorCommands.SUA_THANH_2
                : MoneyPhraseTranslatorCommands.SUA_KHOAN_3.formatted(turn.id))
                + (turn.current.amount() + spending.value(EverydayText.compact(turn.spoken.substring(add.start(1), add.end(1))))) + "đ"));
        return Decision.next();
    }

    /** Ngày, chiều thu chi, danh mục, tên của khoản vừa ghi. */
    private Decision<PhraseStep> changeDetails(MoneyEdit turn) {
        // Ngày khác
        var move = MoneyPhraseTranslatorPatterns.MOVED.matcher(turn.f);
        if (move.matches()) {
            LocalDate day = EverydayText.pastDay(move.group(1), turn.today);
            if (day == null) return Decision.of(PhraseStep.say(MoneyPhraseTranslatorMessages.NGAY_CHI_KHONG_HOP_LE));
            if (turn.live) return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.KHOAN_NAY_LA.formatted((move.group(1)
                    .equals(ConversationWords.HOM_QUA) || move.group(1).equals(ConversationWords.BUA_QUA)
                    ? MoneyPhraseTranslatorMessages.HOM_QUA : EverydayText.DAY.format(day)))));
            return Decision.of(PhraseStep.say(expenseEntryService.moveEntry(turn.uid, turn.current.id(), day)));
        }
        if (MoneyPhraseTranslatorPatterns.CAI_KHOAN_NAY_DO.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.say(expenseEntryService.flipEntry(turn.uid, turn.current.id(), true)));
        if (MoneyPhraseTranslatorPatterns.CAI_KHOAN_NAY_DO_2.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.say(expenseEntryService.flipEntry(turn.uid, turn.current.id(), false)));
        var tag = MoneyPhraseTranslatorPatterns.CAI_KHOAN_NAY_DO_3.matcher(turn.f);
        if (tag.matches()) {
            String category = spending.exactCategory(tag.group(1));
            if (category != null && turn.live) return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.KHOAN_NAY_LA.formatted(category)));
            if (category != null) return Decision.of(PhraseStep.say(expenseEntryService.tagEntry(turn.uid, turn.current.id(), category)));
        }
        var rename = MoneyPhraseTranslatorPatterns.DOI_SUA_TEN_NOI.matcher(turn.f);
        if (rename.matches()) return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.SUA_KHOAN_THANH.formatted(turn.id,
                turn.s.substring(rename.start(1)))));
        if (MoneyPhraseTranslatorPatterns.UA_GHI_NHAM_ROI.matcher(turn.f).matches())
            return Decision.of(PhraseStep.as(MoneyPhraseTranslatorCommands.XOA_KHOAN_2.formatted(turn.id)));
        return Decision.of(null);
    }
}
