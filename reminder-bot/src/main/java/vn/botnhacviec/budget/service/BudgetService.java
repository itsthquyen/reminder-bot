package vn.botnhacviec.budget.service;

import vn.botnhacviec.expense.service.FinanceContextService.Pending;
import vn.botnhacviec.expense.service.FinanceContextService.State;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

/** Monthly limits include personal and trip expenses. Principal repayments are separate. */
public interface BudgetService {

    record Limit(long id, String category,long amount,long spent,long revision) {}

    record Rule(long id,String phrase,String category,long revision) {}

    String category(long uid,String label);

    void setLimit(long uid,LocalDate today,String category,long value,long expectedId);

    List<Limit> limits(long uid,LocalDate date);

    String outlook(long uid, LocalDate date, boolean alertsOnly);

    String warning(long uid,LocalDate date,String category);

    String handle(long uid,String text,LocalDate today,State s,Pending p,long now);
}
