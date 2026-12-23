package vn.botnhacviec.expense.dto;

import java.time.Instant;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record PendingEntryChange(long user, long id, long amount, long revision, String token, Instant until) {}
