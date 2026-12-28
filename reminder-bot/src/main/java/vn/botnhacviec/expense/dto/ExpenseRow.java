package vn.botnhacviec.expense.dto;

import java.time.LocalDate;

import static vn.botnhacviec.language.utils.SpendingText.*;

public record ExpenseRow(long id, LocalDate day, long amount, String label, boolean income, long revision,String category) {}
