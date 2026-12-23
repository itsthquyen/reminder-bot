package vn.botnhacviec.expense.repository;

import vn.botnhacviec.expense.dto.DebtEventUndo;
import vn.botnhacviec.expense.dto.SharedBillRow;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

/** Truy vấn cơ sở dữ liệu của MoneyPlanService. */
public interface MoneyPlanRepository {

    List<Long> findSpendingTripByUserIdAndActive(long uid);

    List<DebtEventUndo> findDebtEventByDebtIdAndId(long uid, long id);

    int updateSharedBillReversedAtByIdAndUserIdAndReversedAt(long now, long id, long uid);

    int deleteSpendingEntryByUserIdAndBillIdAndAmount(long uid, long id, long amount);

    int updatePersonalDebtAmountClosedByUserIdAndIdAndRevision(long amount, boolean closed, long uid, long id, long revision);

    int insertDebtEvent(long uid, long debtId, long id, long beforeVnd, long afterVnd, LocalDate occurredOn, long now, long reversalOf);

    int insertSharedBill(long uid, Long walletId, Long tripId, String labelEnc, LocalDate today, long total, long own);

    Long findSharedBillByUserId(long uid);

    int updateDebtEventBillIdKindByUserIdAndDebtId(long bill, long uid, long id);

    int insertSpendingEntry(long uid, Long tripId, Long walletId, Long bill, LocalDate spentOn, String labelEnc, boolean isIncome, long amount, Object categoryOverride);

    List<String> findWalletTransferByUserId(long uid);

    List<String> findSharedBillByUserId2(long uid);

    /** Hóa đơn chia gần nhất chưa hoàn tác, hoặc đúng hóa đơn có mã đã cho. */
    List<SharedBillRow> findLatestSharedBill(long uid, Long id);
}
