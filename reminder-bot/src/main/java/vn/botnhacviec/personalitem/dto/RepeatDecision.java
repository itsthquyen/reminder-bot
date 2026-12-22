package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record RepeatDecision(LocalDate birthday,boolean skip) {}
