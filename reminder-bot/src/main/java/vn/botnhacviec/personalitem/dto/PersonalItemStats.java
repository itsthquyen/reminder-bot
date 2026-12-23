package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record PersonalItemStats(long income,long expense,long previousExpense,long forecast,long fixed,long unpaid,long saved,long largest,String largestLabel) {}
