package vn.botnhacviec.budget.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record BudgetLimit(long id, String category,long amount,long spent,long revision) {}
