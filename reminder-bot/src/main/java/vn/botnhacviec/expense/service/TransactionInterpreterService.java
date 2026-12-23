package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.InterpretedTransactions;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

/** The provider can assign source amounts to labels, never choose IDs or execute operations. */
public interface TransactionInterpreterService {



    boolean enabled();

    boolean requested(String text);

    InterpretedTransactions prepare(String raw);
}
