package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ExpenseQuestionTranslatorCommands;
import vn.botnhacviec.conversation.constants.ExpenseQuestionTranslatorMessages;
import vn.botnhacviec.conversation.constants.ExpenseQuestionTranslatorPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ExpenseQuestionTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;

@Service
public class ExpenseQuestionTranslatorImpl implements ExpenseQuestionTranslator {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseReportService expenseReportService;
    private final ConversationMemoryService conversationMemoryService;
    private final TimeProvider time;

    public ExpenseQuestionTranslatorImpl(
            ExpenseConversationService spending, FinanceFocusService financeFocusService, ExpenseReportService expenseReportService,
            ConversationMemoryService conversationMemoryService,
            TimeProvider time) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseReportService = expenseReportService;
        this.conversationMemoryService = conversationMemoryService;
        this.time = time;
    }

    @Override
    public PhraseStep questions(AppUser user, long account, String s, String f, String low, LocalDate today) {
        return Decision.firstOf(new ExpenseQuestion(user, account, s, f, low, today), null,
                this::budgets, this::tripsAndWallets, this::debts, this::totals);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class ExpenseQuestion {
        private final AppUser user;
        private final long account;
        private final String s;
        private final String f;
        private final String low;
        private final LocalDate today;
        private long uid;
        private String when;
        private String category;

        private ExpenseQuestion(AppUser user, long account, String s, String f, String low, LocalDate today) {
            this.user = user;
            this.account = account;
            this.s = s;
            this.f = f;
            this.low = low;
            this.today = today;
        }
    }

    /** Ngân sách. */
    private Decision<PhraseStep> budgets(ExpenseQuestion turn) {
        turn.uid = turn.user.getId();
        if (MoneyMention.has(turn.f) || ExpenseQuestionTranslatorPatterns.NHAC_GHI_CHU_LUU.matcher(turn.f).matches()) return Decision.of(null);
        turn.when = EverydayText.period(turn.f, turn.today);
        // Ngân sách
        turn.category = spending.categoryIn(turn.f);
        if (ExpenseQuestionTranslatorPatterns.CON_DUOC_TIEU_XAI.matcher(turn.f).matches()
                || ExpenseQuestionTranslatorPatterns.CON_LAI_BAO_NHIEU.matcher(turn.f).matches() && turn.category != null)
            return Decision.of(PhraseStep.as(turn.category == null ? ExpenseQuestionTranslatorCommands.NGAN_SACH
                    : ExpenseQuestionTranslatorCommands.NGAN_SACH_CON_BAO_NHIEU.formatted(turn.category)));
        if (ExpenseQuestionTranslatorPatterns.QUA_TAY_VUNG_TIEU.matcher(turn.f).matches()
                && ExpenseQuestionTranslatorPatterns.KHONG_CHUA_KO.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as("/taichinh"));
        return Decision.next();
    }

    /** Chuyến đi, ví. */
    private Decision<PhraseStep> tripsAndWallets(ExpenseQuestion turn) {
        // Chuyến đi
        if (ExpenseQuestionTranslatorPatterns.TONG_CHI_CA_CHUYEN.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.TONG_CHI_CHUYEN_NAY));
        if (ExpenseQuestionTranslatorPatterns.CAC_MAY_NHUNG_CHUYEN.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.DANH_SACH_CHUYEN));
        // Ví
        if (ExpenseQuestionTranslatorPatterns.VI_NAO_CAI_CON.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.DANH_SACH_VI));
        for (String wallet : spending.walletNames(turn.uid))
            if (ExpenseQuestionTranslatorPatterns.walletBalance(ChatLanguage.fold(wallet)).matcher(turn.f)
                    .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.VI_CON_BAO_NHIEU.formatted(wallet)));
        return Decision.next();
    }

    /** Nợ. */
    private Decision<PhraseStep> debts(ExpenseQuestion turn) {
        // Nợ
        if (ExpenseQuestionTranslatorPatterns.NHUNG_AI_VAN_CON.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.AI_NO_TOI));
        if (ExpenseQuestionTranslatorPatterns.NO_NAN_CONG_TINH.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.CONG_NO));
        if (ExpenseQuestionTranslatorPatterns.KHOAN_CAI_MON_NO.matcher(turn.f).matches()) {
            var all = financeFocusService.balances(turn.uid);
            if (all.size() == 1) return Decision.of(PhraseStep.as(all.getFirst().receivable()
                    ? ExpenseQuestionTranslatorCommands.CON_NO_TOI_BAO_NHIEU.formatted(all.getFirst().name())
                    : ExpenseQuestionTranslatorCommands.TOI_CON_NO_BAO_NHIEU.formatted(all.getFirst().name())));
            return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.CONG_NO));
        }
        // Vừa nói chuyện chi tiêu thì "hôm nay bao nhiêu" là hỏi tổng chi
        if (!turn.when.isEmpty() && RecentKind.EXPENSE.equals(conversationMemoryService.recent(turn.account).last())
                && ExpenseQuestionTranslatorPatterns.THE_VAY_CON_HOM.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.TONG_CHI.formatted(turn.when)));
        return Decision.next();
    }

    /** Khoản lớn nhất, trung bình, tổng chi. */
    private Decision<PhraseStep> totals(ExpenseQuestion turn) {
        // Khoản lớn nhất, trung bình
        if (ExpenseQuestionTranslatorPatterns.KHOAN_MUC_CAI_THU.matcher(turn.f).matches())
            return Decision.of(biggest(turn.uid, turn.account, turn.when.isEmpty() ? ExpenseQuestionTranslatorMessages.THANG_NAY : turn.when, turn.today));
        if (ExpenseQuestionTranslatorPatterns.TRUNG_BINH_QUAN_TIEU.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.say(expenseReportService.average(turn.uid, turn.today)));
        if (ExpenseQuestionTranslatorPatterns.CHI_TIEU_THANG_NAY.matcher(turn.f).matches())
            return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.THANG_NAY_TOI_TIEU_NHIEU));
        if (ExpenseQuestionTranslatorPatterns.CHO_MINH_TOI_XEM.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("thu chi " + turn.when));
        if (ExpenseQuestionTranslatorPatterns.CHO_MINH_TOI_XEM_2.matcher(turn.f).matches() && !turn.when.isEmpty()
                || ExpenseQuestionTranslatorPatterns.HOM_NAY_QUA_KIA.matcher(turn.f)
                        .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.CHI_TIET_THU.formatted(turn.when)));
        if (ExpenseQuestionTranslatorPatterns.DOT_XAI_TIEU_NUONG.matcher(turn.f).matches() && turn.category == null
                && !ExpenseQuestionTranslatorPatterns.THU_KIEM_LUONG_NO.matcher(turn.f)
                        .matches()) return Decision.of(PhraseStep.as(ExpenseQuestionTranslatorCommands.TONG_CHI.formatted(
                                (turn.when.isEmpty() ? ExpenseQuestionTranslatorMessages.HOM_NAY : turn.when))));
        return Decision.of(null);
    }

    @Override
    public PhraseStep biggest(long uid, long account, String when, LocalDate today) {
        var id = expenseReportService.largestId(uid, when, today);
        var old = conversationMemoryService.recent(account);
        id.ifPresent(x -> conversationMemoryService.remember(account,
                new RecentItem(old.reminder(), x, old.note(), RecentKind.EXPENSE, time.now().getEpochSecond()),
                TalkTimeouts.RECENT_ITEM_SECONDS));
        conversationMemoryService.topic(account, TopicKind.EXPENSE_REPORT, when);
        return PhraseStep.say(expenseReportService.largest(uid, when, today));
    }
}
