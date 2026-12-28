package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import vn.botnhacviec.expense.service.WalletTurnService;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseTurnService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;
import java.time.LocalDate;
import java.util.Optional;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class WalletTurnServiceImpl implements WalletTurnService {

    private final ExpenseTurnService turns;
    private final ExpenseBatchService batch;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final WalletService wallets;
    private final MoneyPlanService plans;
    private final ConversationFocusService pending;

    public WalletTurnServiceImpl(ExpenseTurnService turns, ExpenseBatchService batch, TimeProvider time,
            FinanceContextService memory, WalletService wallets, MoneyPlanService plans, ConversationFocusService pending) {
        this.turns = turns;
        this.batch = batch;
        this.time = time;
        this.memory = memory;
        this.wallets = wallets;
        this.plans = plans;
        this.pending = pending;
    }

    @Override
    public Optional<OutgoingMessage> withWallet(AppUser user,long account,String raw,FinanceContext s,
                                                 InterpretedTransactions ai) {
        return Decision.firstOf(new WalletTurn(user, account, raw, s, ai), null,
                this::hypothetical, this::answerDraft, this::otherTalk, this::routeWithWallet);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class WalletTurn {
        private final AppUser user;
        private final long account;
        private final String raw;
        private final FinanceContext s;
        private final InterpretedTransactions ai;
        private long uid;
        private long now;
        private LocalDate today;
        private String text;
        private String f;
        private PendingFinanceAction draft;
        private boolean approval;

        private WalletTurn(AppUser user, long account, String raw, FinanceContext s, InterpretedTransactions ai) {
            this.user = user;
            this.account = account;
            this.raw = raw;
            this.s = s;
            this.ai = ai;
        }
    }

    /** Câu giả sử thì không ghi. */
    private Decision<Optional<OutgoingMessage>> hypothetical(WalletTurn turn) {
        turn.uid=turn.user.getId();
        turn.now=memory.now();
        turn.today=time.nowIn(turn.user.zone()).toLocalDate();
        turn.text=ExpenseConversationPatterns.WITH_WALLET_PATTERN.matcher(TextNormalizer.nfc(turn.raw.strip())).replaceAll(" ");
        turn.f=ExpenseConversationPatterns.WITH_WALLET_PATTERN_2.matcher(ChatLanguage.fold(turn.text)).replaceFirst("").strip();
        // “khoan” trong “sua khoan vua ghi” là danh từ, không phải yêu cầu tạm dừng.
        if(turn.ai==null && !ExpenseConversationPatterns.RECENT_CORRECTION.matcher(turn.f).matches()
                && NaturalVietnamese.hypothetical(IncomeSource.intentText(turn.text))
                && !ExpenseConversationPatterns.NHAC_DAT_LICH_HEN.matcher(turn.f).matches()) {
            turn.s.pending=null;
            pending.clear(turn.account, FocusSlot.EXPENSE_CONFIRMATION);
            return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.CAU_NAY_CHUA_XAC_DINH));
        }
        turn.draft=turn.s.pending;
        turn.approval=ExpenseConversationPatterns.DONG_XAC_NHAN_OK.matcher(turn.f).matches();
        return Decision.next();
    }

    /** Đồng ý hoặc bổ sung cho bản nháp đang chờ. */
    private Decision<Optional<OutgoingMessage>> answerDraft(WalletTurn turn) {
        if(turn.draft!=null && turn.draft.action().equals(ExpenseCodes.PLAN) && turn.approval) { 
            turn.s.pending=null;
            if(turn.now>=turn.draft.expires()) return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.BAN_XEM_TRUOC_DA_HET));
            var plan=plans.decode(turn.draft.text());
            try {
                String result=plans.commit(turn.uid,plan,turn.today);
                turn.s.debt(0);
                return Decision.of(ExpenseConversationServiceImpl.reply(result));
            } catch(IllegalArgumentException ex) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.CHUA_GHI.formatted(ex.getMessage())));
            }
        }
        if(turn.draft!=null && turn.draft.action().equals(ExpenseCodes.PEOPLE) && turn.now<turn.draft.expires() && !turn.raw.contains("?")
                && !ExpenseConversationPatterns.HUY_THOI_KHONG_BO.matcher(turn.f).matches()
                        && ExpenseConversationPatterns.WITH_WALLET_PATTERN_1.matcher(turn.text).matches()) {
            String[] names=ExpenseConversationPatterns.VA_VOI.split(turn.text);
            turn.s.pending=null;
            if(names.length!=turn.draft.target()-1) return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.SO_TEN_CHUA_KHOP_GUI));
            turn.text=ExpenseConversationMessages.TOI_TRA_CHIA_DEU.formatted(turn.draft.amount(), turn.text);
            turn.f=ChatLanguage.fold(turn.text);
        }
        return Decision.next();
    }

    /** Hủy, câu của bộ khác, lịch sử chuyển ví. */
    private Decision<Optional<OutgoingMessage>> otherTalk(WalletTurn turn) {
        if(ExpenseConversationPatterns.HUY_THOI_KHONG_BO_2.matcher(turn.f).matches()
                && turn.draft!=null) return Decision.of(turns.route(turn.user,turn.account,turn.raw,turn.s));
        if(turn.ai==null && (ExpenseConversationPatterns.GHI_CHU_LUU_TIM.matcher(turn.f).matches() ||
                ExpenseConversationPatterns.NHAC_DAT_LICH_HEN_2.matcher(turn.f).matches() || ChatLanguage.password(turn.text)))
            return Decision.of(turns.route(turn.user,turn.account,turn.raw,turn.s));
        if(ExpenseConversationPatterns.LICH_SU_CHUYEN_VI.matcher(turn.f).matches()) { 
            turn.s.pending=null;
            return Decision.of(ExpenseConversationServiceImpl.reply(plans.history(turn.uid,turn.f.contains(ExpenseWords.CHUYEN_VI))));
        }
        if (turn.ai == null && MoneyIntent.money(ChatLanguage.fold(normalizeMoney(turn.text)))) {
            String reason = IncomeSource.holdReason(turn.f);
            if (reason != null) {
                turn.s.pending = null;
                batch.clear(turn.account);
                return Decision.of(ExpenseConversationServiceImpl.reply(reason));
            }
        }
        return Decision.next();
    }

    /** Ghi vào ví được nói tới, không nói thì ví mặc định. */
    private Decision<Optional<OutgoingMessage>> routeWithWallet(WalletTurn turn) {
        Long defaultId=wallets.primary(turn.uid);
        boolean continued=turn.draft!=null && turn.now<turn.draft.expires()
                && (turn.approval || ExpenseConversationPatterns.DA_TRA_ROI_THEM.matcher(turn.f).matches()
                || ExpenseConversationPatterns.PEOPLE_UNIT_WHO_PAY.matcher(turn.draft.action()).matches());
        Long selected=continued?turn.s.wallet:defaultId;
        try {
            var decision=plans.parse(turn.uid,turn.text,turn.today,turn.ai,selected);
            if(decision!=null) {
                turn.s.pending=null;
                pending.clear(turn.account, FocusSlot.EXPENSE_CONFIRMATION);
                if(decision.answer()!=null) return Decision.of(ExpenseConversationServiceImpl.reply(decision.answer()));
                turn.s.ask(ExpenseCodes.PLAN,0,0,0,plans.encode(decision.plan()),turn.now);
                return Decision.of(ExpenseConversationServiceImpl.reply(
                        ExpenseConversationMessages.XEM_TRUOC_CHUA_GHI_NHAN.formatted(decision.plan().preview())));
            }
            var choice=wallets.select(turn.uid,turn.text,selected);
            if(choice.wallet()!=null) wallets.require(turn.uid,choice.wallet());
            turn.s.wallet=choice.wallet();
            if(!turn.text.equals(choice.text())) {
                if(ExpenseConversationPatterns.TONG_CHI_THU_THONG.matcher(turn.f)
                        .matches()) return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.DE_KIEM_TRA_SO_DU));
                if(turn.raw.contains("?") || !MoneyIntent.money(ChatLanguage.fold(normalizeMoney(choice.text()))))
                    return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.HAY_GHI_RO_SO_TIEN));
                turn.text=choice.text();
            }
        } catch(IllegalArgumentException | ArithmeticException ex) {
            turn.s.pending=null;
            return Decision.of(ExpenseConversationServiceImpl.reply(
                    ExpenseConversationMessages.CHUA_GHI_2.formatted(
                    (ex instanceof IllegalArgumentException?ex.getMessage():ExpenseConversationMessages.KIEM_TRA_SO_TIEN))));
        }
        return Decision.of(turns.route(turn.user,turn.account,turn.text,turn.s));
    }
}
