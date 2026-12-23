package vn.botnhacviec.budget.service;

import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

/** Monthly limits include personal and trip expenses. Principal repayments are separate. */
public interface BudgetService {



    String category(long uid,String label);

    void setLimit(long uid,LocalDate today,String category,long value,long expectedId);

    List<BudgetLimit> limits(long uid,LocalDate date);

    String outlook(long uid, LocalDate date, boolean alertsOnly);

    /** detail là nhóm nhỏ như “Cà phê”, có thể trùng category. */
    String warning(long uid,LocalDate date,String category,String detail);

    String handle(long uid,String text,LocalDate today,FinanceContext s,PendingFinanceAction p,long now);
}
