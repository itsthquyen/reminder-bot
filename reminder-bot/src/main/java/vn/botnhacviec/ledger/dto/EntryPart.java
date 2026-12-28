package vn.botnhacviec.ledger.dto;

import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.util.*;

public record EntryPart(String label,long amount,boolean remainder,String category) {
    public String getSubcategory() { return ExpenseCategory.classify(label,category).detail(); }
    public EntryPart(String label,long amount,boolean remainder) { this(label,amount,remainder,MoneyIntent.category(label,false)); }
}
