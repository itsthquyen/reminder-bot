package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.EntryPart;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface ExpenseEntryEditService {



    Map<Long,List<EntryPart>> parts(long uid);

    boolean linked(long uid,long id);

    String handle(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction p,long now);
}
