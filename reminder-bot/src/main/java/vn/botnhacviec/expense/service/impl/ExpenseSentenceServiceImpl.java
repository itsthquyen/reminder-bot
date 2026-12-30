package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.DebtInTalk;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import vn.botnhacviec.expense.service.EntryQuickActionService;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.ExpenseSentenceService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.WalletTurnService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.feedback.constants.FeedbackReason;
import vn.botnhacviec.feedback.service.ConversationFeedbackService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import java.util.List;
import java.util.Optional;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseSentenceServiceImpl implements ExpenseSentenceService {

    private final ExpenseBatchService batch;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final DebtLedgerService ledger;
    private final FinancePolicyService policy;
    private final ConversationFeedbackService feedback;
    private final ConversationFocusService pending;
    private final ExpenseEntryService expenseEntryService;
    private final WalletTurnService walletTurns;
    private final EntryQuickActionService quick;

    public ExpenseSentenceServiceImpl(ExpenseBatchService batch, TimeProvider time, FinanceContextService memory,
            DebtLedgerService ledger, FinancePolicyService policy, ConversationFeedbackService feedback,
            ConversationFocusService pending, ExpenseEntryService expenseEntryService, WalletTurnService walletTurns,
            EntryQuickActionService quick) {
        this.batch = batch;
        this.time = time;
        this.memory = memory;
        this.ledger = ledger;
        this.policy = policy;
        this.feedback = feedback;
        this.pending = pending;
        this.expenseEntryService = expenseEntryService;
        this.walletTurns = walletTurns;
        this.quick = quick;
    }

    @Override
    public Decision<Optional<OutgoingMessage>> handleSentence(ExpenseSentence turn) {
        var title=ExpenseCommandParser.titleEdit(turn.raw);
        Optional<OutgoingMessage> result;
        if(title.isPresent()) {
            turn.state.pending=null;
            pending.clear(turn.account, FocusSlot.EXPENSE_CONFIRMATION);
            result=ExpenseConversationServiceImpl.reply(expenseEntryService.renameEntry(turn.uid,title.get(),turn.state));
        } else result=walletTurns.withWallet(turn.user,turn.account,turn.raw,turn.state,turn.ai);
        if(!ChatLanguage.fold(turn.raw).startsWith(ExpenseWords.SUA_DONG_) && result.isPresent() &&
                result.get().buttons().stream().flatMap(List::stream).noneMatch(b->b.data().startsWith("batch:"))) batch.clear(turn.account);
        if(result.isEmpty()) memory.clear(turn.account);
        else {
            policy.measure(turn.state.pending!=null?"pending":"handled",turn.started);
            if(turn.state.pending!=null) {
                FeedbackReason problem=switch(turn.state.pending.action()) {
                    case ExpenseCodes.UNIT->FeedbackReason.UNIT;
                    case ExpenseCodes.DIRECTION->FeedbackReason.DIRECTION;
                    case ExpenseCodes.WHO->FeedbackReason.WHO;
                    case ExpenseCodes.REPEAT->FeedbackReason.DUPLICATE;
                    default->null;
                };
                if(problem!=null) feedback.record(turn.uid,time.nowIn(turn.user.zone()).toLocalDate(),problem);
            }
            memory.save(turn.uid,turn.account,turn.state);
            result=result.map(r->quick.withActions(r,turn.state));
            if(turn.state.debt!=0) pending.put(turn.account,FocusSlot.DEBT_TALK,
                    new DebtInTalk(turn.state.debt,ledger.side(turn.uid,true).stream().anyMatch(d->d.id()==turn.state.debt)),
                    memory.now()+TalkTimeouts.RECENT_ITEM_SECONDS);
            else if(ExpenseConversationPatterns.DEBT_BOOK.matcher(result.get().text()).lookingAt()
                    && ledger.all(turn.uid).stream().filter(d->d.amount()>0).count()>1) pending.clear(turn.account,FocusSlot.DEBT_TALK);
            if(turn.state.pending==null && (turn.state.debt!=0 || turn.state.report!=null || turn.state.entry!=0))
                pending.put(turn.account,turn.state.debt==0?FocusSlot.FINANCE_CONTEXT:
                        ledger.side(turn.uid,true).stream()
                                .anyMatch(d->d.id()==turn.state.debt)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,turn.state,
                                memory.now()+TalkTimeouts.CONTEXT_SECONDS);
            memory.record(turn.uid,turn.account,turn.sourceId,result.get(),turn.msg.nativeId(),turn.state);
        }
        return Decision.of(result);
    }
}
