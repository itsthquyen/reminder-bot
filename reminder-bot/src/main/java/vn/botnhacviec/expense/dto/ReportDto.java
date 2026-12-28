package vn.botnhacviec.expense.dto;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.wallet.dto.WalletView;

import java.time.LocalDate;
import java.util.List;

public record ReportDto(LocalDate today, LocalDate from, LocalDate to, long income, long expense,
                     long repayments, long collections,long advanced,List<WalletView> wallets,List<BudgetLimit> budgets,
                             List<TripDto> trips, List<EntryDto> entries) {
    public List<String> getExpenseCategories() { return ExpenseCategory.GROUPS; }
}
