package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.FinanceFocusPatterns;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.dto.DebtInTalk;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class FinanceFocusServiceImpl implements FinanceFocusService {

    private final FinanceContextService memory;
    private final DebtLedgerService ledger;
    private final ConversationFocusService focus;

    public FinanceFocusServiceImpl(FinanceContextService memory, DebtLedgerService ledger, ConversationFocusService focus) {
        this.memory = memory;
        this.ledger = ledger;
        this.focus = focus;
    }

    private long debtInTalk(long uid,long account) {
        long id=memory.load(uid,account).debt;
        if(id!=0) return id;
        var kept=focus.get(account,FocusSlot.DEBT_TALK,DebtInTalk.class);
        return kept==null?0:kept.id();
    }

    @Override
    public String pendingAction(long uid,long account) {
        var p=memory.load(uid,account).pending;
        return p==null || memory.now()>=p.expires()?null:p.action();
    }

    @Override
    public String pendingText(long uid,long account) {
        var p=memory.load(uid,account).pending;
        return p==null || p.text()==null?"":p.text();
    }

    @Override
    public List<DebtBalance> balances(long uid) {
        return ledger.all(uid).stream().filter(d->d.amount()>0).map(d->new DebtBalance(d.name(),d.amount(),d.receivable())).toList();
    }

    @Override
    public Optional<DebtBalance> lastBalance(long uid,long account) {
        long id=debtInTalk(uid,account);
        return ledger.all(uid).stream().filter(d->d.id()==id && d.amount()>0).findFirst().map(d->new DebtBalance(d.name(),d.amount(),d.receivable()));
    }

    @Override
    public boolean awaiting(long uid,long account) { return memory.load(uid,account).pending!=null; }

    @Override
    public long entryFocus(long uid,long account) { return memory.load(uid,account).entry; }

    @Override
    public boolean lastDebtWasPayment(long uid,long account) {
        long id=debtInTalk(uid,account);
        if(id==0) return false;
        var history=ledger.history(uid,id);
        return !history.isEmpty() && FinanceFocusPatterns.PAY_CORRECT_UNDO.matcher(history.getFirst().kind()).matches();
    }

    @Override
    public String budgetFocus(long uid,long account) { return memory.load(uid,account).budget; }

    @Override
    public Optional<Long> debtForReminder(long uid,long account,String text) {
        String f=FinanceFocusPatterns.DEBT_FOR_REMINDER_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("");
        if(!f.contains("nhac") || !f.contains("tra ")) return Optional.empty();
        var state=memory.load(uid,account);
        var matches=ledger.side(uid,false).stream().filter(d->d.amount()>0 && (
                f.endsWith("tra not") && d.id()==state.debt ||
                f.endsWith("tra no "+ChatLanguage.fold(d.name())) ||
                f.endsWith("tra "+ChatLanguage.fold(d.name())))).toList();
        return matches.size()==1?Optional.of(matches.getFirst().id()):Optional.empty();
    }
}
