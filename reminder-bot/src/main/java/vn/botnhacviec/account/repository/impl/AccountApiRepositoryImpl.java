package vn.botnhacviec.account.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.account.dto.AdminAccountDto;
import vn.botnhacviec.account.repository.AccountApiRepository;

import java.time.*;
import java.util.*;

@Repository
public class AccountApiRepositoryImpl implements AccountApiRepository {

    private static final String FIND_CHANNEL_ACCOUNT_BY_USER_ID_AND_DM_OPEN =
            "select distinct channel from channel_account where user_id=? and dm_open=true";
    private static final String DELETE_PERSONAL_CONTEXT_BY_USER_ID =
            "delete from personal_context where user_id=?";
    private static final String DELETE_FINANCE_PROPOSAL_BY_USER_ID =
            "delete from finance_proposal where user_id=?";
    private static final String DELETE_FINANCE_SESSION_BY_USER_ID =
            "delete from finance_session where user_id=?";
    private static final String DELETE_CONVERSATION_FOCUS_BY_USER_ID =
            "delete from conversation_focus where account_id in (select id from channel_account where user_id=?)";
    private static final String DELETE_PENDING_CHOICE_BY_USER_ID =
            "delete from pending_choice where account_id in (select id from channel_account where user_id=?)";
    private static final String FIND_CHANNEL_ACCOUNT_BY_USER_ID =
            "select id from channel_account where user_id=?";
    private static final String COUNT_CHANNEL_ACCOUNT_BY_LAST_INBOUND_AT =
            "select count(distinct user_id) from channel_account where last_inbound_at>=?";

    private final JdbcTemplate db;

    public AccountApiRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<String> findChannelAccountByUserIdAndDmOpen(long uid) {
        return db.queryForList(FIND_CHANNEL_ACCOUNT_BY_USER_ID_AND_DM_OPEN, String.class, uid);
    }

    @Override
    public int deletePersonalContextByUserId(long id) {
        return db.update(DELETE_PERSONAL_CONTEXT_BY_USER_ID, id);
    }

    @Override
    public int deleteFinanceProposalByUserId(long id) {
        return db.update(DELETE_FINANCE_PROPOSAL_BY_USER_ID, id);
    }

    @Override
    public int deleteFinanceSessionByUserId(long id) {
        return db.update(DELETE_FINANCE_SESSION_BY_USER_ID, id);
    }

    @Override
    public int deleteConversationFocusByUserId(long id) {
        return db.update(DELETE_CONVERSATION_FOCUS_BY_USER_ID, id);
    }

    @Override
    public int deletePendingChoiceByUserId(long id) {
        return db.update(DELETE_PENDING_CHOICE_BY_USER_ID, id);
    }

    @Override
    public List<Long> findChannelAccountByUserId(long id) {
        return db.queryForList(FIND_CHANNEL_ACCOUNT_BY_USER_ID, Long.class, id);
    }

    @Override
    public Long run(String where) {
        return db.queryForObject("select count(*)"+where, Long.class);
    }

    @Override
    public Long run2(String where) {
        return db.queryForObject("select count(*)"+where+" and u.suspended=true", Long.class);
    }

    @Override
    public Long countChannelAccountByLastInboundAt(java.sql.Timestamp lastInboundAt) {
        return db.queryForObject(COUNT_CHANNEL_ACCOUNT_BY_LAST_INBOUND_AT, Long.class, lastInboundAt);
    }

    @Override
    public Long run3(String where, String filter, String like, String q) {
        return db.queryForObject("select count(*)"+where+filter, Long.class, like, q);
    }

    @Override
    public List<AdminAccountDto> findChannelAccountByUserId2(String where, String filter, String like, String q, int value) {
        return db.query("select u.id,u.display_name,u.suspended,u.created_at,"+
                "(select max(last_inbound_at) from channel_account where user_id=u.id),"+
                "(select coalesce(sum(media_bytes),0) from note where user_id=u.id)"+where+filter+
                " order by u.id desc limit 20 offset ?", (rs,i) -> new AdminAccountDto(rs.getLong(1),rs.getString(2),
                    rs.getBoolean(3),rs.getTimestamp(4).toInstant().toString(),
                    rs.getTimestamp(5)==null ? null : rs.getTimestamp(5).toInstant().toString(),rs.getLong(6)), like, q, value);
    }
}
