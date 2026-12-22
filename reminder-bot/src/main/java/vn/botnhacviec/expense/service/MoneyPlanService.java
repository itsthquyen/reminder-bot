package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.dto.MoneyPlan;
import vn.botnhacviec.expense.dto.MoneyPlanDecision;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface MoneyPlanService {




    String encode(MoneyPlan p);

    MoneyPlan decode(String s);

    MoneyPlanDecision parse(long uid,String raw,LocalDate day,InterpretedTransactions ai,Long chosen);

    String commit(long uid,MoneyPlan p,LocalDate today);

    String history(long uid,boolean transfers);
}
