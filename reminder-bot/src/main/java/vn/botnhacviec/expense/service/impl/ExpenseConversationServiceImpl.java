package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.expense.service.ExpenseGateService;
import vn.botnhacviec.expense.service.ReceiptPreviewService;
import vn.botnhacviec.expense.service.ExpenseSentenceService;
import vn.botnhacviec.expense.service.ExpenseTopicService;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import vn.botnhacviec.expense.service.ExpenseSessionService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseTurnService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.dto.WalletView;
import vn.botnhacviec.wallet.service.WalletService;

import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseConversationServiceImpl implements ExpenseConversationService {
    private final ExpenseTurnService turns;

    private final ExpenseBatchService batch;
    private final FinanceContextService memory;
    private final WalletService wallets;
    private final ConversationFocusService pending;

    @Override
    public void forget(Long account) {
        sessions.clear(account);
        for (var slot : List.of(FocusSlot.DEBT_CONTEXT, FocusSlot.FINANCE_CONTEXT, FocusSlot.RECEIVABLE_CONTEXT,
                FocusSlot.DEBT_TALK)) pending.clear(account, slot);
    }

    @Override
    @Transactional
    public Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction) {
        return receipts.mediaPreview(user, account, text, voice, direction);
    }

    @Override
    public void clear(Long account) {
        sessions.clear(account);
    }

    private final ExpenseSessionService sessions;
    private final ExpenseTopicService topics;
    private final ExpenseSentenceService sentences;
    private final ReceiptPreviewService receipts;
    private final ExpenseGateService gate;

    public ExpenseConversationServiceImpl(ExpenseBatchService batch,
            FinanceContextService memory, ConversationFocusService pending, WalletService wallets, ExpenseTurnService turns,
                    ExpenseSessionService sessions, ExpenseTopicService topics, ExpenseSentenceService sentences,
                    ReceiptPreviewService receipts, ExpenseGateService gate) {
        this.gate = gate;
        this.receipts = receipts;
        this.sentences = sentences;
        this.topics = topics;
        this.sessions = sessions;
        this.turns = turns;
        this.wallets=wallets;
        this.pending=pending;
        this.batch = batch;
        this.memory=memory;
    }

    @Override
    @Transactional
    public Optional<String> approveBatch(long uid,long account) {
        return batch.approval(uid,account).map(data->data.startsWith("batch:")?turns.confirm(uid,account,data):data);
    }
    @Override
    public List<EntryView> draft(long uid,long account) { return batch.lines(uid,account); }
    @Override
    public OutgoingMessage editDraft(long uid,long account,int row,long amount) { return batch.change(uid,account,row,amount); }
    @Override
    public OutgoingMessage addToDraft(long uid,long account,String label,long amount) { return batch.add(uid,account,label,amount); }
    @Override
    public boolean deletePending(long account) {
        return sessions.deletePending(account);
    }
    @Override
    public List<String> walletNames(long uid) { return wallets.list(uid).stream().filter(w->!w.archived()).map(WalletView::name).toList(); }
    @Override
    public String categoryIn(String folded) {
        return ExpenseCategory.GROUPS.stream().filter(g->(" "+folded+" ").contains(" "+ChatLanguage.fold(g)+" ")).findFirst().orElse(null);
    }
    @Override
    public String exactCategory(String folded) {
        return ExpenseCategory.GROUPS.stream().filter(g->ChatLanguage.fold(g).equals(folded)).findFirst().orElse(null);
    }
    @Override
    public long value(String amount) {
        var m=MONEY.matcher(ChatLanguage.fold(normalizeMoney(amount)));
        try { return m.matches()?parseAmount(m.group(1),m.group(2)):0; }
        catch(IllegalArgumentException|ArithmeticException e) { return 0; }
    }

    @Override
    @Transactional
    public Optional<OutgoingMessage> handle(AppUser user, Long account, String raw, IncomingMessage msg, InterpretedTransactions ai) {
        return Decision.firstOf(new ExpenseSentence(user, account, raw, msg, ai), null,
                gate::beforeTurn, topics::backToTopic, this::replyToEntry, sentences::handleSentence);
    }

    /** Trả lời thẳng vào tin của một khoản. */
    private Decision<Optional<OutgoingMessage>> replyToEntry(ExpenseSentence turn) {
        if(turn.msg.replyTo()!=null && ExpenseConversationPatterns.THOI_SUA_DOI_THANH.matcher(ChatLanguage.fold(turn.raw)).matches()) {
            var ref=memory.target(turn.uid,turn.account,turn.msg.replyTo());
            if(ref==null) return Decision.of(reply(ExpenseConversationMessages.KHONG_TIM_THAY_GIAO_DICH));
            turn.state.entry(ref.id(),ref.revision());
            turn.state.pending=null;
            if(Character.isDigit(turn.raw.charAt(0))) turn.raw=ExpenseConversationMessages.SUA_THANH.formatted(turn.raw);
        }
        return Decision.next();
    }

    @Override
    public void delivered(long account,String source) { memory.delivered(account,source); }

    @Override
    @Transactional
    public String confirm(Long uid, Long account, String data) {
        return turns.confirm(uid, account, data);
    }

    static Optional<OutgoingMessage> reply(String message) {
        return Optional.of(OutgoingMessage.of(message));
    }
}
