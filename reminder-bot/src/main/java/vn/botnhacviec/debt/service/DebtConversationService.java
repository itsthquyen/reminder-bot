package vn.botnhacviec.debt.service;

import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;

import java.time.LocalDate;

public interface DebtConversationService {

    String paymentReport(long uid,String f,LocalDate today);

    String handle(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction pending,long now);
}
