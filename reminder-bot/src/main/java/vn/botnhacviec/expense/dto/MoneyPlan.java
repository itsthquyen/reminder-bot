package vn.botnhacviec.expense.dto;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record MoneyPlan(String kind,String label,LocalDate day,Long wallet,Long destination,Long trip,
            long total,long fee,List<MoneyPlanShare> shares,List<InterpretedLine> lines,String preview) {}
