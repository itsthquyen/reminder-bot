package vn.botnhacviec.expense.service;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

/** The provider can assign source amounts to labels, never choose IDs or execute operations. */
public interface TransactionInterpreterService {

    record Line(String label,long amount,boolean income) {}

    record Result(List<Line> lines,String source,String error) {}

    boolean enabled();

    boolean requested(String text);

    Result prepare(String raw);
}
