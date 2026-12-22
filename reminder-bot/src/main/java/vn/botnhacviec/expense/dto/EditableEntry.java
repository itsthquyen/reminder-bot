package vn.botnhacviec.expense.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record EditableEntry(long id,String label,long amount,long revision,boolean income,Long trip) {}
