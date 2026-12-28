package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.expense.dto.ReceiptRetry;
import vn.botnhacviec.expense.repository.FinanceReplyDeliveryRepository;

import java.time.*;
import java.util.*;

@Repository
public class FinanceReplyDeliveryRepositoryImpl implements FinanceReplyDeliveryRepository {

    private static final String FIND_FINANCE_RECEIPT_BY_NEXT_ATTEMPT_AND_ATTEMPTS_AND_EXPIRES_AT =
            "select user_id,account_id,source_id from finance_receipt where next_attempt<=? and attempts<3 and expires_at>? order by next_attempt limit 20";
    private static final String UPDATE_FINANCE_RECEIPT_NEXT_ATTEMPT_ATTEMPTS_BY_ACCOUNT_ID_AND_SOURCE_ID_AND_NEXT_ATTEMPT =
            "update finance_receipt set next_attempt=?,attempts=attempts+1 where account_id=? and source_id=? and next_attempt<=?";

    private final JdbcTemplate db;

    public FinanceReplyDeliveryRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<ReceiptRetry> findFinanceReceiptByNextAttemptAndAttemptsAndExpiresAt(long now) {
        return db.query(FIND_FINANCE_RECEIPT_BY_NEXT_ATTEMPT_AND_ATTEMPTS_AND_EXPIRES_AT,
                (rs,i)->new ReceiptRetry(rs.getLong(1),rs.getLong(2),rs.getString(3)), now, now);
    }

    @Override
    public int updateFinanceReceiptNextAttemptAttemptsByAccountIdAndSourceIdAndNextAttempt(long nextAttempt, long accountId, String sourceId, long now) {
        return db.update(UPDATE_FINANCE_RECEIPT_NEXT_ATTEMPT_ATTEMPTS_BY_ACCOUNT_ID_AND_SOURCE_ID_AND_NEXT_ATTEMPT, nextAttempt, accountId, sourceId, now);
    }
}
