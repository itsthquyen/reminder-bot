package vn.botnhacviec.expense.dto;

import java.time.Instant;

public record PendingEntryChange(long user, long id, long amount, long revision, String token, Instant until) {}
