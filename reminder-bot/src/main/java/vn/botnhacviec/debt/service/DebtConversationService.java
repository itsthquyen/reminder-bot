package vn.botnhacviec.debt.service;

import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;

import java.time.LocalDate;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface DebtConversationService {

    String paymentReport(long uid,String f,LocalDate today);

    String handle(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction pending,long now);
}
