package vn.botnhacviec.budget.service;

import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;

import java.time.LocalDate;
import java.util.*;

/** Monthly limits include personal and trip expenses. Principal repayments are separate. */
public interface BudgetService {

    String category(long uid,String label);

    /** Nhớ cách xếp nhóm của người dùng: lần sau gặp tên này thì dùng nhóm này. */
    void learnCategory(long uid,String phrase,String category);

    void setLimit(long uid,LocalDate today,String category,long value,long expectedId);

    List<BudgetLimit> limits(long uid,LocalDate date);

    String outlook(long uid, LocalDate date, boolean alertsOnly);

    /** detail là nhóm nhỏ như “Cà phê”, có thể trùng category. */
    String warning(long uid,LocalDate date,String category,String detail);

    String handle(long uid,String text,LocalDate today,FinanceContext s,PendingFinanceAction p,long now);
}
