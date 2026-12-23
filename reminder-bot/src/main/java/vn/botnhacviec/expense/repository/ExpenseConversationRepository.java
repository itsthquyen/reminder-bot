package vn.botnhacviec.expense.repository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của ExpenseConversationService. */
public interface ExpenseConversationRepository {

    Long lockAppUserById(long uid);

    List<String> findLabelEncOfSpendingEntryByUserIdAndIdAndRevision(long uid, long id, long revision);

    List<Long> findSpendingTripByUserIdAndActive(long uid);

    List<Map<String,Object>> findSpendingEntryByUserIdAndId(long uid, long id);

    Long sumSpendingEntryByUserIdAndSpentOn(long uid, LocalDate spentOn, LocalDate day);

    List<Map<String,Object>> findSpendingEntryByUserIdAndId2(Long userId, long id);

    Long lockAppUserById2(Long uid);

    int deleteSpendingEntryByIdAndUserIdAndAmount(long id, Long uid, long amount, long revision);

    int updateSpendingTripActiveByUserIdAndActive(long uid);

    int insertSpendingTrip(long uid, String titleEnc);

    int updateSpendingTripActiveByUserIdAndId(long uid, long id);

    int updateSpendingTripActiveByUserIdAndId2(long uid, long id);

    int insertSpendingEntry(long uid, Long tripId, java.sql.Date spentOn, long amount, String labelEnc, boolean income, String custom, Long walletId);

    Long findSpendingEntryByUserId(long uid);
}
