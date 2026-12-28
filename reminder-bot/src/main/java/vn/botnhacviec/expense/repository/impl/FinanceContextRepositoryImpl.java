package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.expense.repository.FinanceContextRepository;
import vn.botnhacviec.ledger.dto.EntryReference;

import java.time.*;
import java.util.*;

@Repository
public class FinanceContextRepositoryImpl implements FinanceContextRepository {

    private static final String FIND_PAYLOAD_ENC_OF_FINANCE_SESSION_BY_ACCOUNT_ID_AND_USER_ID_AND_EXPIRES_AT =
            "select payload_enc from finance_session where account_id=? and user_id=? and expires_at>?";
    private static final String DELETE_FINANCE_SESSION_BY_ACCOUNT_ID =
            "delete from finance_session where account_id=?";
    private static final String INSERT_FINANCE_SESSION =
            "insert into finance_session(account_id,user_id,payload_enc,expires_at) values(?,?,?,?)";
    private static final String FIND_RESULT_ENC_OF_FINANCE_RECEIPT_BY_ACCOUNT_ID_AND_USER_ID_AND_SOURCE_ID =
            "select result_enc from finance_receipt where account_id=? and user_id=? and source_id=?";
    private static final String FIND_FINANCE_RECEIPT_BY_ACCOUNT_ID_AND_USER_ID_AND_NATIVE_ID =
            "select entry_id,entry_revision from finance_receipt where account_id=? and user_id=? and native_id=? and entry_id is not null and expires_at>?";
    private static final String INSERT_FINANCE_RECEIPT =
            "insert into finance_receipt(account_id,user_id,source_id,result_enc,expires_at,next_attempt,native_id,entry_id,entry_revision)"
            + " values(?,?,?,?,?,?,?,?,?)";
    private static final String UPDATE_FINANCE_RECEIPT_NEXT_ATTEMPT_BY_ACCOUNT_ID_AND_SOURCE_ID =
            "update finance_receipt set next_attempt=null where account_id=? and source_id=?";
    private static final String DELETE_FINANCE_SESSION_BY_EXPIRES_AT =
            "delete from finance_session where expires_at<=?";
    private static final String DELETE_FINANCE_RECEIPT_BY_EXPIRES_AT =
            "delete from finance_receipt where expires_at<=?";
    private static final String DELETE_FINANCE_PROPOSAL_BY_EXPIRES_AT =
            "delete from finance_proposal where expires_at<=?";

    private final JdbcTemplate db;

    public FinanceContextRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<String> findPayloadEncOfFinanceSessionByAccountIdAndUserIdAndExpiresAt(long account, long uid, long expiresAt) {
        return db.queryForList(FIND_PAYLOAD_ENC_OF_FINANCE_SESSION_BY_ACCOUNT_ID_AND_USER_ID_AND_EXPIRES_AT, String.class, account, uid, expiresAt);
    }

    @Override
    public int deleteFinanceSessionByAccountId(long account) {
        return db.update(DELETE_FINANCE_SESSION_BY_ACCOUNT_ID, account);
    }

    @Override
    public int insertFinanceSession(long account, long uid, String payloadEnc, long expiresAt) {
        return db.update(INSERT_FINANCE_SESSION, account, uid, payloadEnc, expiresAt);
    }

    @Override
    public List<String> findResultEncOfFinanceReceiptByAccountIdAndUserIdAndSourceId(long account, long uid, String id) {
        return db.queryForList(FIND_RESULT_ENC_OF_FINANCE_RECEIPT_BY_ACCOUNT_ID_AND_USER_ID_AND_SOURCE_ID, String.class, account, uid, id);
    }

    @Override
    public List<EntryReference> findFinanceReceiptByAccountIdAndUserIdAndNativeId(long account, long uid, long nativeId, long expiresAt) {
        return db.query(FIND_FINANCE_RECEIPT_BY_ACCOUNT_ID_AND_USER_ID_AND_NATIVE_ID,
                (rs,i)->new EntryReference(rs.getLong(1),rs.getLong(2)), account, uid, nativeId, expiresAt);
    }

    @Override
    public int insertFinanceReceipt(long account, long uid, String id, String resultEnc, long expiresAt, Long nextAttempt, Long nativeId,
            Long entryId, long entryRevision) {
        return db.update(INSERT_FINANCE_RECEIPT, account, uid, id, resultEnc, expiresAt, nextAttempt, nativeId, entryId, entryRevision);
    }

    @Override
    public int updateFinanceReceiptNextAttemptByAccountIdAndSourceId(long account, String source) {
        return db.update(UPDATE_FINANCE_RECEIPT_NEXT_ATTEMPT_BY_ACCOUNT_ID_AND_SOURCE_ID, account, source);
    }

    @Override
    public int deleteFinanceSessionByExpiresAt(long expiresAt) {
        return db.update(DELETE_FINANCE_SESSION_BY_EXPIRES_AT, expiresAt);
    }

    @Override
    public int deleteFinanceReceiptByExpiresAt(long expiresAt) {
        return db.update(DELETE_FINANCE_RECEIPT_BY_EXPIRES_AT, expiresAt);
    }

    @Override
    public int deleteFinanceProposalByExpiresAt(long expiresAt) {
        return db.update(DELETE_FINANCE_PROPOSAL_BY_EXPIRES_AT, expiresAt);
    }
}
