package vn.botnhacviec.expense.listener;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.user.dto.AccountsMerged;

/** Gộp tài khoản: chuyển sổ thu chi, ví, nợ và chuyến đi sang tài khoản giữ lại. */
@Component
public class ExpenseMergeListener {

    private final ExpenseEntryService service;

    public ExpenseMergeListener(ExpenseEntryService service) {
        this.service = service;
    }

    @EventListener
    @Order(0)
    public void merged(AccountsMerged accounts) {
        service.moveUser(accounts.from(), accounts.to());
    }
}
