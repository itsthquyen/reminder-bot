package vn.botnhacviec.expense.repository;

import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.expense.dto.EntryPart;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của ExpenseEntryEditService. */
public interface ExpenseEntryEditRepository {

    void findSpendingPartByUserId(Map<Long,List<EntryPart>> result, long uid);

    Long countSpendingEntryByEntryId(long uid, long id);

    List<EditableEntry> findSpendingEntryByUserIdAndRefundOfAndTransferId(long id, Object [] userId);

    List<Long> findSpendingTripByUserIdAndActive(long uid);

    int insertSpendingEntry(long uid, Long trip, LocalDate date, long amount, String labelEnc, Long walletId);

    Long findSpendingEntryByUserId(long uid);

    int deleteSpendingPartByUserIdAndEntryId(long uid, long id);

    int insertSpendingPart(long uid, long id, String labelEnc, long amount, boolean remainder);

    int updateSpendingEntryAmountByUserIdAndIdAndRevision(long next, long uid, long id, long version);

    List<AbstractMap.SimpleEntry<Long,String>> findSpendingTripByUserId(long uid);

    int updateSpendingEntrySpentOnByUserIdAndId(LocalDate spentOn, long uid, long id);

    int updateSpendingEntryCategoryOverrideByUserIdAndId(String categoryOverride, long uid, long id);

    int insertSpendingTrip(long uid, String titleEnc);

    Long findSpendingTripByUserId2(long uid);

    int updateSpendingEntryTripIdByUserIdAndId(Long tripId, long uid, long id);

    Long sumSpendingEntryByUserIdAndRefundOf(long uid, long id);

    int updateSpendingEntryRevisionAmountByUserIdAndIdAndRevision(long amount, long uid, long id, long version);

    int insertSpendingEntry2(LocalDate date, long value, long uid, long id);
}
