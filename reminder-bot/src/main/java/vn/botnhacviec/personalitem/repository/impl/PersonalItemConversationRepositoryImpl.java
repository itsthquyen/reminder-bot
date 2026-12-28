package vn.botnhacviec.personalitem.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.personalitem.dto.PersonalItemFocus;
import vn.botnhacviec.personalitem.repository.PersonalItemConversationRepository;

import java.time.*;
import java.util.*;

@Repository
public class PersonalItemConversationRepositoryImpl implements PersonalItemConversationRepository {

    private static final String DELETE_PERSONAL_CONTEXT_BY_EXPIRES =
            "delete from personal_context where expires<=?";
    private static final String DELETE_PERSONAL_RECEIPT_BY_EXPIRES =
            "delete from personal_receipt where expires<=?";
    private static final String FIND_ITEM_ID_OF_PERSONAL_CONTEXT_BY_ACCOUNT_ID_AND_USER_ID_AND_STEP =
            "select item_id from personal_context where account_id=? and user_id=? and step='OPEN' and expires>?";
    private static final String DELETE_PERSONAL_CONTEXT_BY_ACCOUNT_ID =
            "delete from personal_context where account_id=?";
    private static final String INSERT_PERSONAL_CONTEXT =
            "insert into personal_context(account_id,user_id,item_id,step,revision,expires) values(?,?,?,?,?,?)";
    private static final String FIND_ANSWER_ENC_OF_PERSONAL_RECEIPT_BY_ACCOUNT_ID_AND_SOURCE_ID_AND_EXPIRES =
            "select answer_enc from personal_receipt where account_id=? and source_id=? and expires>?";
    private static final String FIND_PERSONAL_CONTEXT_BY_ACCOUNT_ID_AND_USER_ID =
            "select item_id,step,revision,expires from personal_context where account_id=? and user_id=?";
    private static final String INSERT_PERSONAL_RECEIPT =
            "insert into personal_receipt(account_id,source_id,answer_enc,expires) values(?,?,?,?)";
    private static final String COUNT_PERSONAL_EVENT_BY_ITEM_ID_AND_EVENT_DAY =
            "select count(*) from personal_event where item_id=? and event_day between ? and ?";

    private final JdbcTemplate db;

    public PersonalItemConversationRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public int deletePersonalContextByExpires(long expires) {
        return db.update(DELETE_PERSONAL_CONTEXT_BY_EXPIRES, expires);
    }

    @Override
    public int deletePersonalReceiptByExpires(long expires) {
        return db.update(DELETE_PERSONAL_RECEIPT_BY_EXPIRES, expires);
    }

    @Override
    public List<Long> findItemIdOfPersonalContextByAccountIdAndUserIdAndStep(long account, long uid, long expires) {
        return db.queryForList(FIND_ITEM_ID_OF_PERSONAL_CONTEXT_BY_ACCOUNT_ID_AND_USER_ID_AND_STEP, Long.class, account, uid, expires);
    }

    @Override
    public int deletePersonalContextByAccountId(long account) {
        return db.update(DELETE_PERSONAL_CONTEXT_BY_ACCOUNT_ID, account);
    }

    @Override
    public int insertPersonalContext(long account, long uid, long itemId, String step, long revision, long expires) {
        return db.update(INSERT_PERSONAL_CONTEXT, account, uid, itemId, step, revision, expires);
    }

    @Override
    public List<String> findAnswerEncOfPersonalReceiptByAccountIdAndSourceIdAndExpires(long account, String source, long expires) {
        return db.queryForList(FIND_ANSWER_ENC_OF_PERSONAL_RECEIPT_BY_ACCOUNT_ID_AND_SOURCE_ID_AND_EXPIRES, String.class, account, source, expires);
    }

    @Override
    public List<PersonalItemFocus> findPersonalContextByAccountIdAndUserId(long account, long uid) {
        return db.query(FIND_PERSONAL_CONTEXT_BY_ACCOUNT_ID_AND_USER_ID,
                (r,i)->new PersonalItemFocus(r.getLong(1),r.getString(2),r.getLong(3),r.getLong(4)), account, uid);
    }

    @Override
    public int insertPersonalReceipt(long account, String source, String answerEnc, long expires) {
        return db.update(INSERT_PERSONAL_RECEIPT, account, source, answerEnc, expires);
    }

    @Override
    public Long countPersonalEventByItemIdAndEventDay(long itemId, LocalDate start, LocalDate today) {
        return db.queryForObject(COUNT_PERSONAL_EVENT_BY_ITEM_ID_AND_EVENT_DAY, Long.class, itemId, start, today);
    }
}
