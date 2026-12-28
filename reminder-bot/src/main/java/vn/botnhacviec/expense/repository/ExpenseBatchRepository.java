package vn.botnhacviec.expense.repository;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của ExpenseBatchService. */
public interface ExpenseBatchRepository {

    List<Long> findSpendingTripByUserIdAndActive(long uid);

    Long lockAppUserById(Long uid);

    List<Long> findSpendingTripByUserIdAndActive2(Long uid);

    Long countFinanceWalletByIdAndUserIdAndArchived(Long id, Long uid);

    int insertSpendingEntry(Long uid, Long tripId, java.sql.Date spentOn, long amount, String labelEnc, boolean isIncome,
            Object categoryOverride, Long walletId);

    String findTimezoneOfAppUserById(Long uid);

    /** Số khoản giống hệt đã ghi trong ngày, để hỏi lại khi trùng. */
    long countSameEntry(long uid, Long trip, LocalDate day, long amount, boolean income);
}
