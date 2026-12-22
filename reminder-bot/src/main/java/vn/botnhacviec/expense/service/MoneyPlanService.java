package vn.botnhacviec.expense.service;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface MoneyPlanService {

    record Share(String name,long amount,long debtId,long revision) {}

    record Plan(String kind,String label,LocalDate day,Long wallet,Long destination,Long trip,
                long total,long fee,List<Share> shares,List<Line> lines,String preview) {}

    record Decision(Plan plan,String answer) {}

    String encode(Plan p);

    Plan decode(String s);

    Decision parse(long uid,String raw,LocalDate day,Result ai,Long chosen);

    String commit(long uid,Plan p,LocalDate today);

    String history(long uid,boolean transfers);
}
