package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.service.FinanceContextService.Pending;
import vn.botnhacviec.expense.service.FinanceContextService.State;
import vn.botnhacviec.expense.utils.MoneyIntent;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface ExpenseEntryEditService {

    record Part(String label,long amount,boolean remainder,String category) {
        public String getSubcategory() { return ExpenseCategory.classify(label,category).detail(); }
        public Part(String label,long amount,boolean remainder) { this(label,amount,remainder,MoneyIntent.category(label,false)); }
    }

    record Item(long id,String label,long amount,long revision,boolean income,Long trip) {}

    Map<Long,List<Part>> parts(long uid);

    boolean linked(long uid,long id);

    String handle(long uid,String text,LocalDate date,State s,Pending p,long now);
}
