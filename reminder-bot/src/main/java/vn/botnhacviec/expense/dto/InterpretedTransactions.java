package vn.botnhacviec.expense.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record InterpretedTransactions(List<InterpretedLine> lines,String source,String error) {}
