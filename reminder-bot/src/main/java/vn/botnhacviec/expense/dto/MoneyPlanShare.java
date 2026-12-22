package vn.botnhacviec.expense.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record MoneyPlanShare(String name,long amount,long debtId,long revision) {}
