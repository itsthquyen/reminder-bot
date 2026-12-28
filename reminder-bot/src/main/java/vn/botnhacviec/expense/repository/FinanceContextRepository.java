package vn.botnhacviec.expense.repository;

import vn.botnhacviec.ledger.dto.EntryReference;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của FinanceContextService. */
public interface FinanceContextRepository {

    List<String> findPayloadEncOfFinanceSessionByAccountIdAndUserIdAndExpiresAt(long account, long uid, long expiresAt);

    int deleteFinanceSessionByAccountId(long account);

    int insertFinanceSession(long account, long uid, String payloadEnc, long expiresAt);

    List<String> findResultEncOfFinanceReceiptByAccountIdAndUserIdAndSourceId(long account, long uid, String id);

    List<EntryReference> findFinanceReceiptByAccountIdAndUserIdAndNativeId(long account, long uid, long nativeId, long expiresAt);

    int insertFinanceReceipt(long account, long uid, String id, String resultEnc, long expiresAt, Long nextAttempt, Long nativeId,
            Long entryId, long entryRevision);

    int updateFinanceReceiptNextAttemptByAccountIdAndSourceId(long account, String source);

    int deleteFinanceSessionByExpiresAt(long expiresAt);

    int deleteFinanceReceiptByExpiresAt(long expiresAt);

    int deleteFinanceProposalByExpiresAt(long expiresAt);
}
