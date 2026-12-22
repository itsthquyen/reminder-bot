package vn.botnhacviec.expense.repository;

import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.SpendingTrip;

import java.time.*;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của ExpenseEntryService. */
public interface ExpenseEntryRepository {

    List<Map<String,Object>> findSpendingEntryByUserIdAndId(long uid, long id);

    int updateSpendingEntryLabelEncByUserIdAndIdAndRevision(String labelEnc, long uid, long id, long version);

    Long lockAppUserById(long uid);

    int updateSpendingEntryRevisionByUserIdAndId(String sql, Object value, long uid, long id);

    List<SpendingTrip> findSpendingTripByUserId(long user);

    int deleteFinanceProposalByUserId(long from, long to);

    int updateFinanceWalletUserIdIsDefaultByUserId(long to, long from);

    int deletePersonalContextByUserId(long from, long to);

    int deletePersonalReceiptByUserId(long from, long to);

    int updatePersonalItemUserIdByUserId(long to, long from);

    int updateSpendingTripUserIdActiveByUserId(long to, long from);

    int updateSpendingEntryUserIdByUserId(long to, long from);

    int deleteConversationFocusByUserId(long from, long to);

    int deleteFinanceSessionByUserId(long from, long to);

    int run(String table, long to, long from);

    int updatePersonalDebtUserIdByUserId(long to, long from);

    int updateSpendingEntryRevisionAmountByUserIdAndId(long amount, long uid, long id);

    /** Các khoản mới ghi nhất, bỏ khoản hoàn tiền. */
    List<EntryView> findLatestEntries(long uid, int limit);
}
