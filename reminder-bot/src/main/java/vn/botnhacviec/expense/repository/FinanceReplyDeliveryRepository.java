package vn.botnhacviec.expense.repository;

import vn.botnhacviec.expense.dto.ReceiptRetry;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của FinanceReplyDeliveryService. */
public interface FinanceReplyDeliveryRepository {

    List<ReceiptRetry> findFinanceReceiptByNextAttemptAndAttemptsAndExpiresAt(long now);

    int updateFinanceReceiptNextAttemptAttemptsByAccountIdAndSourceIdAndNextAttempt(long nextAttempt, long accountId, String sourceId, long now);
}
