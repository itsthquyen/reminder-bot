package vn.botnhacviec.debt.service;

import vn.botnhacviec.ledger.dto.FinanceContext;
import java.time.LocalDate;

/** Người khác nợ mình: ai đang nợ, cho vay, được trả. */
public interface IncomingDebtService {

    /** Null nếu câu không nói về tiền người khác nợ mình. */
    String incoming(long uid,String text,String f,boolean question,LocalDate today,FinanceContext s,long now);
}
