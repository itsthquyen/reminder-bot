package vn.botnhacviec.personalitem.repository;

import vn.botnhacviec.personalitem.dto.PersonalItemEvent;
import vn.botnhacviec.personalitem.dto.PersonalItemRow;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của PersonalItemService. */
public interface PersonalItemRepository {

    void findPersonalEventByUserId(long uid, Long only, Map<Long,Map<LocalDate,Long>> history);

    List<Long> findRecurringIdOfSpendingEntryByUserIdAndRecurringPeriod(long uid, LocalDate recurringPeriod);

    List<PersonalItemEvent> findPersonalEventByItemId(long id);

    Long sumSpendingEntryByUserIdAndSpentOnAndIsIncome(long uid, LocalDate start, LocalDate end, boolean income);

    List<Map<String,Object>> findSpendingEntryByUserIdAndIsIncomeAndRefundOf(long uid, LocalDate first, LocalDate date);

    int updateReminderStatusByIdAndUserIdAndStatus(Long id, long uid);

    List<String> findTitleEncOfPersonalItemByUserIdAndKindAndId(long uid, String kind, Long value, Long id);

    int insertPersonalItem(long uid, String kind, String enc, String desc, LocalDate dueOn, Long parentId, Long blockedBy, int priority, long amount, Integer cycleDay, Long reminder, LocalDate now);

    Long findPersonalItemByUserId(long uid);

    int updatePersonalItemTitleEncDetailEncByUserIdAndId(String enc, String desc, LocalDate dueOn, Long blockedBy, int priority, long amount, Integer cycleDay, Long reminder, long uid, Long id);

    Long countPersonalItemByBlockedByAndStage(long id);

    int updatePersonalItemStageReminderIdByIdAndUserId(String action, Long reminder, long id, long uid);

    int insertSpendingEntry(long uid, LocalDate now, long amount, String labelEnc, String categoryOverride, Long walletId, long id, LocalDate period);

    int insertPersonalEvent(long id, LocalDate now, long amount, String periodKey);

    int insertPersonalEvent2(long id, LocalDate now, String periodKey);

    int deletePersonalEventByItemIdAndPeriodKey(long id, String periodKey);

    int insertPersonalEvent3(long id, LocalDate now, String action, long delta);

    int updatePersonalItemRevisionByIdAndUserId(long id, long uid);

    List<Map<String,Object>> findPersonalItemByUserIdAndReminderId(long uid, long reminderId);

    Long countSpendingEntryByUserIdAndRecurringIdAndRecurringPeriod(long uid, long id, LocalDate recurringPeriod);

    Long countPersonalEventByItemIdAndEventDay(long id, LocalDate date);

    LocalDate findDueOnOfPersonalItemByIdAndUserId(long id, long uid);

    int deleteSpendingEntryByUserIdAndRecurringIdAndRecurringPeriod(long uid, long id, LocalDate period);

    int updatePersonalItemDetailEncByUserIdAndId(String detailEnc, long uid, long id);

    Long countPersonalItemByParentIdAndBlockedBy(long id);

    int deletePersonalContextByUserIdAndItemId(long uid, long id);

    int deletePersonalItemByUserIdAndId(long uid, long id);

    /** Mọi mục của người dùng, mới nhất trước, hoặc chỉ một mục. */
    List<PersonalItemRow> findPersonalItems(long uid, Long only);
}
