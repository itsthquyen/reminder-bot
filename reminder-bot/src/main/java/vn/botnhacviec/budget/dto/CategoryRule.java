package vn.botnhacviec.budget.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record CategoryRule(long id,String phrase,String category,long revision) {}
