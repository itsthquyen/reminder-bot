package vn.botnhacviec.expense.dto;

public record PendingFinanceAction(String action, long target, long revision, long amount, String text, long expires) {}
