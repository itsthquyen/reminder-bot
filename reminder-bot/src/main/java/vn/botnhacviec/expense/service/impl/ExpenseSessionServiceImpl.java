package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.service.ExpenseSessionService;
import vn.botnhacviec.expense.dto.PendingEntryChange;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseSessionServiceImpl implements ExpenseSessionService {

    private final ExpenseBatchService batch;
    private final FinanceContextService memory;
    private final ConversationFocusService pending;

    public ExpenseSessionServiceImpl(ExpenseBatchService batch, FinanceContextService memory,
            ConversationFocusService pending) {
        this.batch = batch;
        this.memory = memory;
        this.pending = pending;
    }

    @Override
    public void clear(Long account) {
        batch.clear(account);
        pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
        memory.clear(account);
    }

    @Override
    public boolean deletePending(long account) { return pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class)!=null; }
}
