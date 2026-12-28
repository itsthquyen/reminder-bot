package vn.botnhacviec.expense.service;

import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;

import java.time.LocalDate;
import java.util.*;

public interface ExpenseEntryEditService {

    boolean linked(long uid,long id);

    String handle(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction p,long now);
}
