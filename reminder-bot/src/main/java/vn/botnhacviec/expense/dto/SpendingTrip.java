package vn.botnhacviec.expense.dto;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record SpendingTrip(long id, String title, boolean active) {}
