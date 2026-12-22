package vn.botnhacviec.expense.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record DebtEventUndo(long event,long debt,long before,long after,long version,String name) {}
