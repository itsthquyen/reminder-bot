package vn.botnhacviec.expense.dto;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record DebtBalance(String name,long amount,boolean receivable) {}
