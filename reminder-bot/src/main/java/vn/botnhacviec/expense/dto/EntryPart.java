package vn.botnhacviec.expense.dto;

import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.utils.MoneyIntent;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record EntryPart(String label,long amount,boolean remainder,String category) {
    public String getSubcategory() { return ExpenseCategory.classify(label,category).detail(); }
    public EntryPart(String label,long amount,boolean remainder) { this(label,amount,remainder,MoneyIntent.category(label,false)); }
}
