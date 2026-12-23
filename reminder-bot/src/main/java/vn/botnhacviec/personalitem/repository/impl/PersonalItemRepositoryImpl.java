package vn.botnhacviec.personalitem.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.personalitem.dto.PersonalItemEvent;
import vn.botnhacviec.personalitem.dto.PersonalItemRow;
import vn.botnhacviec.personalitem.repository.PersonalItemRepository;

import java.time.*;
import java.util.*;

@Repository
public class PersonalItemRepositoryImpl implements PersonalItemRepository {

    private static final String FIND_RECURRING_ID_OF_SPENDING_ENTRY_BY_USER_ID_AND_RECURRING_PERIOD =
            "select recurring_id from spending_entry where user_id=? and recurring_period=?";
    private static final String FIND_PERSONAL_EVENT_BY_ITEM_ID =
            "select id,event_day,kind,amount from personal_event where item_id=? order by id desc limit 100";
    private static final String SUM_SPENDING_ENTRY_BY_USER_ID_AND_SPENT_ON_AND_IS_INCOME =
            "select coalesce(sum(case when refund_of is null then amount else -amount end),0) from spending_entry where user_id=? and spent_on between ? and ? and is_income=?";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_REFUND_OF =
            "select amount,label_enc from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 1";
    private static final String UPDATE_REMINDER_STATUS_BY_ID_AND_USER_ID_AND_STATUS =
            "update reminder set status='CANCELLED' where id=? and user_id=? and status='PENDING'";
    private static final String FIND_TITLE_ENC_OF_PERSONAL_ITEM_BY_USER_ID_AND_KIND_AND_ID =
            "select title_enc from personal_item where user_id=? and kind=? and coalesce(parent_id,0)=? and id<>?";
    private static final String INSERT_PERSONAL_ITEM =
            "insert into personal_item(user_id,kind,title_enc,detail_enc,due_on,parent_id,blocked_by,priority,amount,cycle_day,reminder_id,created_on) values(?,?,?,?,?,?,?,?,?,?,?,?)";
    private static final String FIND_PERSONAL_ITEM_BY_USER_ID =
            "select max(id) from personal_item where user_id=?";
    private static final String UPDATE_PERSONAL_ITEM_TITLE_ENC_DETAIL_ENC_BY_USER_ID_AND_ID =
            "update personal_item set title_enc=?,detail_enc=?,due_on=?,blocked_by=?,priority=?,amount=?,cycle_day=?,reminder_id=?,revision=revision+1 where user_id=? and id=?";
    private static final String COUNT_PERSONAL_ITEM_BY_BLOCKED_BY_AND_STAGE =
            "select count(*) from personal_item where blocked_by=? and stage<>'TODO'";
    private static final String UPDATE_PERSONAL_ITEM_STAGE_REMINDER_ID_BY_ID_AND_USER_ID =
            "update personal_item set stage=?,reminder_id=? where id=? and user_id=?";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,spent_on,amount,label_enc,is_income,category_override,wallet_id,recurring_id,recurring_period) values(?,?,?,?,false,?,?,?,?)";
    private static final String INSERT_PERSONAL_EVENT =
            "insert into personal_event(item_id,event_day,kind,amount,period_key) values(?,?,'PAY',?,?)";
    private static final String INSERT_PERSONAL_EVENT2 =
            "insert into personal_event(item_id,event_day,kind,amount,period_key) values(?,?,'LOG',1,?)";
    private static final String DELETE_PERSONAL_EVENT_BY_ITEM_ID_AND_PERIOD_KEY =
            "delete from personal_event where item_id=? and period_key=?";
    private static final String INSERT_PERSONAL_EVENT3 =
            "insert into personal_event(item_id,event_day,kind,amount) values(?,?,?,?)";
    private static final String UPDATE_PERSONAL_ITEM_REVISION_BY_ID_AND_USER_ID =
            "update personal_item set revision=revision+1 where id=? and user_id=?";
    private static final String FIND_PERSONAL_ITEM_BY_USER_ID_AND_REMINDER_ID =
            "select id,kind,due_on from personal_item where user_id=? and reminder_id=?";
    private static final String COUNT_SPENDING_ENTRY_BY_USER_ID_AND_RECURRING_ID_AND_RECURRING_PERIOD =
            "select count(*) from spending_entry where user_id=? and recurring_id=? and recurring_period=?";
    private static final String COUNT_PERSONAL_EVENT_BY_ITEM_ID_AND_EVENT_DAY =
            "select count(*) from personal_event where item_id=? and event_day=?";
    private static final String FIND_DUE_ON_OF_PERSONAL_ITEM_BY_ID_AND_USER_ID =
            "select due_on from personal_item where id=? and user_id=?";
    private static final String DELETE_SPENDING_ENTRY_BY_USER_ID_AND_RECURRING_ID_AND_RECURRING_PERIOD =
            "delete from spending_entry where user_id=? and recurring_id=? and recurring_period=?";
    private static final String UPDATE_PERSONAL_ITEM_DETAIL_ENC_BY_USER_ID_AND_ID =
            "update personal_item set detail_enc=?,revision=revision+1 where user_id=? and id=?";
    private static final String COUNT_PERSONAL_ITEM_BY_PARENT_ID_AND_BLOCKED_BY =
            "select count(*) from personal_item where parent_id=? or blocked_by=?";
    private static final String DELETE_PERSONAL_CONTEXT_BY_USER_ID_AND_ITEM_ID =
            "delete from personal_context where user_id=? and item_id=?";
    private static final String DELETE_PERSONAL_ITEM_BY_USER_ID_AND_ID =
            "delete from personal_item where user_id=? and id=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public PersonalItemRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public void findPersonalEventByUserId(long uid, Long only, Map<Long,Map<LocalDate,Long>> history) {
        String filter = only == null ? "" : " and p.id=?";
        db.query("select e.item_id,e.event_day,e.amount from personal_event e join personal_item p on p.id=e.item_id where p.user_id=?"+filter, r->{history.computeIfAbsent(r.getLong(1),k->new HashMap<>()).merge(r.getObject(2,LocalDate.class),r.getLong(3),Math::addExact);}, only == null ? new Object[]{uid} : new Object[]{uid, only});
    }

    @Override
    public List<Long> findRecurringIdOfSpendingEntryByUserIdAndRecurringPeriod(long uid, LocalDate recurringPeriod) {
        return db.queryForList(FIND_RECURRING_ID_OF_SPENDING_ENTRY_BY_USER_ID_AND_RECURRING_PERIOD, Long.class, uid, recurringPeriod);
    }

    @Override
    public List<PersonalItemEvent> findPersonalEventByItemId(long id) {
        return db.query(FIND_PERSONAL_EVENT_BY_ITEM_ID, (r,i)->new PersonalItemEvent(r.getLong(1),r.getObject(2,LocalDate.class),r.getString(3),r.getLong(4)), id);
    }

    @Override
    public Long sumSpendingEntryByUserIdAndSpentOnAndIsIncome(long uid, LocalDate start, LocalDate end, boolean income) {
        return db.queryForObject(SUM_SPENDING_ENTRY_BY_USER_ID_AND_SPENT_ON_AND_IS_INCOME, Long.class, uid, start, end, income);
    }

    @Override
    public List<Map<String,Object>> findSpendingEntryByUserIdAndIsIncomeAndRefundOf(long uid, LocalDate first, LocalDate date) {
        return db.queryForList(FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_REFUND_OF, uid, first, date);
    }

    @Override
    public int updateReminderStatusByIdAndUserIdAndStatus(Long id, long uid) {
        return db.update(UPDATE_REMINDER_STATUS_BY_ID_AND_USER_ID_AND_STATUS, id, uid);
    }

    @Override
    public List<String> findTitleEncOfPersonalItemByUserIdAndKindAndId(long uid, String kind, Long value, Long id) {
        return db.queryForList(FIND_TITLE_ENC_OF_PERSONAL_ITEM_BY_USER_ID_AND_KIND_AND_ID, String.class, uid, kind, value, id);
    }

    @Override
    public int insertPersonalItem(long uid, String kind, String enc, String desc, LocalDate dueOn, Long parentId, Long blockedBy, int priority, long amount, Integer cycleDay, Long reminder, LocalDate now) {
        return db.update(INSERT_PERSONAL_ITEM, uid, kind, enc, desc, dueOn, parentId, blockedBy, priority, amount, cycleDay, reminder, now);
    }

    @Override
    public Long findPersonalItemByUserId(long uid) {
        return db.queryForObject(FIND_PERSONAL_ITEM_BY_USER_ID, Long.class, uid);
    }

    @Override
    public int updatePersonalItemTitleEncDetailEncByUserIdAndId(String enc, String desc, LocalDate dueOn, Long blockedBy, int priority, long amount, Integer cycleDay, Long reminder, long uid, Long id) {
        return db.update(UPDATE_PERSONAL_ITEM_TITLE_ENC_DETAIL_ENC_BY_USER_ID_AND_ID, enc, desc, dueOn, blockedBy, priority, amount, cycleDay, reminder, uid, id);
    }

    @Override
    public Long countPersonalItemByBlockedByAndStage(long id) {
        return db.queryForObject(COUNT_PERSONAL_ITEM_BY_BLOCKED_BY_AND_STAGE, Long.class, id);
    }

    @Override
    public int updatePersonalItemStageReminderIdByIdAndUserId(String action, Long reminder, long id, long uid) {
        return db.update(UPDATE_PERSONAL_ITEM_STAGE_REMINDER_ID_BY_ID_AND_USER_ID, action, reminder, id, uid);
    }

    @Override
    public int insertSpendingEntry(long uid, LocalDate now, long amount, String labelEnc, String categoryOverride, Long walletId, long id, LocalDate period) {
        return db.update(INSERT_SPENDING_ENTRY, uid, now, amount, labelEnc, categoryOverride, walletId, id, period);
    }

    @Override
    public int insertPersonalEvent(long id, LocalDate now, long amount, String periodKey) {
        return db.update(INSERT_PERSONAL_EVENT, id, now, amount, periodKey);
    }

    @Override
    public int insertPersonalEvent2(long id, LocalDate now, String periodKey) {
        return db.update(INSERT_PERSONAL_EVENT2, id, now, periodKey);
    }

    @Override
    public int deletePersonalEventByItemIdAndPeriodKey(long id, String periodKey) {
        return db.update(DELETE_PERSONAL_EVENT_BY_ITEM_ID_AND_PERIOD_KEY, id, periodKey);
    }

    @Override
    public int insertPersonalEvent3(long id, LocalDate now, String action, long delta) {
        return db.update(INSERT_PERSONAL_EVENT3, id, now, action, delta);
    }

    @Override
    public int updatePersonalItemRevisionByIdAndUserId(long id, long uid) {
        return db.update(UPDATE_PERSONAL_ITEM_REVISION_BY_ID_AND_USER_ID, id, uid);
    }

    @Override
    public List<Map<String,Object>> findPersonalItemByUserIdAndReminderId(long uid, long reminderId) {
        return db.queryForList(FIND_PERSONAL_ITEM_BY_USER_ID_AND_REMINDER_ID, uid, reminderId);
    }

    @Override
    public Long countSpendingEntryByUserIdAndRecurringIdAndRecurringPeriod(long uid, long id, LocalDate recurringPeriod) {
        return db.queryForObject(COUNT_SPENDING_ENTRY_BY_USER_ID_AND_RECURRING_ID_AND_RECURRING_PERIOD, Long.class, uid, id, recurringPeriod);
    }

    @Override
    public Long countPersonalEventByItemIdAndEventDay(long id, LocalDate date) {
        return db.queryForObject(COUNT_PERSONAL_EVENT_BY_ITEM_ID_AND_EVENT_DAY, Long.class, id, date);
    }

    @Override
    public LocalDate findDueOnOfPersonalItemByIdAndUserId(long id, long uid) {
        return db.queryForObject(FIND_DUE_ON_OF_PERSONAL_ITEM_BY_ID_AND_USER_ID, LocalDate.class, id, uid);
    }

    @Override
    public int deleteSpendingEntryByUserIdAndRecurringIdAndRecurringPeriod(long uid, long id, LocalDate period) {
        return db.update(DELETE_SPENDING_ENTRY_BY_USER_ID_AND_RECURRING_ID_AND_RECURRING_PERIOD, uid, id, period);
    }

    @Override
    public int updatePersonalItemDetailEncByUserIdAndId(String detailEnc, long uid, long id) {
        return db.update(UPDATE_PERSONAL_ITEM_DETAIL_ENC_BY_USER_ID_AND_ID, detailEnc, uid, id);
    }

    @Override
    public Long countPersonalItemByParentIdAndBlockedBy(long id) {
        return db.queryForObject(COUNT_PERSONAL_ITEM_BY_PARENT_ID_AND_BLOCKED_BY, Long.class, id, id);
    }

    @Override
    public int deletePersonalContextByUserIdAndItemId(long uid, long id) {
        return db.update(DELETE_PERSONAL_CONTEXT_BY_USER_ID_AND_ITEM_ID, uid, id);
    }

    @Override
    public int deletePersonalItemByUserIdAndId(long uid, long id) {
        return db.update(DELETE_PERSONAL_ITEM_BY_USER_ID_AND_ID, uid, id);
    }

    @Override
    public List<PersonalItemRow> findPersonalItems(long uid, Long only) {
        String sql = "select p.* from personal_item p where p.user_id=?" + (only == null ? "" : " and p.id=?") + " order by p.id desc";
        return db.query(sql, (rs, i) -> new PersonalItemRow(rs.getLong("id"), rs.getString("kind"), crypto.decryptText(rs.getString("title_enc")),
                crypto.decryptText(rs.getString("detail_enc")), rs.getObject("due_on", LocalDate.class), rs.getObject("parent_id", Long.class),
                rs.getObject("blocked_by", Long.class), rs.getString("stage"), rs.getInt("priority"), rs.getLong("amount"),
                rs.getObject("cycle_day", Integer.class), rs.getLong("revision"), rs.getObject("reminder_id", Long.class),
                rs.getObject("created_on", LocalDate.class)), only == null ? new Object[]{uid} : new Object[]{uid, only});
    }
}
