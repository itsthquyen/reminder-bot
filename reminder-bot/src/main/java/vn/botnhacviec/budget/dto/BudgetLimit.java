package vn.botnhacviec.budget.dto;

import java.util.*;

public record BudgetLimit(long id, String category,long amount,long spent,long revision) {}
