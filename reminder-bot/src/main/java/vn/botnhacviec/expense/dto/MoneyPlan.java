package vn.botnhacviec.expense.dto;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.language.utils.SpendingText.*;

public record MoneyPlan(String kind,String label,LocalDate day,Long wallet,Long destination,Long trip,
            long total,long fee,List<MoneyPlanShare> shares,List<InterpretedLine> lines,String preview) {}
