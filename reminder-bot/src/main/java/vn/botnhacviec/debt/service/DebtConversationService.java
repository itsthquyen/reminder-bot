package vn.botnhacviec.debt.service;

import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinanceContextService.State;

import java.time.LocalDate;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface DebtConversationService {

    String paymentReport(long uid,String f,LocalDate today);

    String handle(long uid,String raw,LocalDate today,State state,FinanceContextService.Pending pending,long now);
}
