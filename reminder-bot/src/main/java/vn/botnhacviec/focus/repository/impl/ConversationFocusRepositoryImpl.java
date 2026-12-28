package vn.botnhacviec.focus.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.focus.repository.ConversationFocusRepository;

import java.time.*;
import java.util.*;

@Repository
public class ConversationFocusRepositoryImpl implements ConversationFocusRepository {

    private static final String COUNT_SPENDING_ENTRY_BY_USER_ID_AND_ID =
            "select count(*) from spending_entry where user_id=? and id=?";
    private static final String LOCK_CHANNEL_ACCOUNT_BY_ID =
            "select id from channel_account where id=? for update";
    private static final String INSERT_CONVERSATION_FOCUS =
            "insert into conversation_focus(account_id,workspace_id,payload_enc,expires_at) values(?,?,?,?)";
    private static final String FIND_PAYLOAD_ENC_OF_CONVERSATION_FOCUS_BY_ACCOUNT_ID_AND_WORKSPACE_ID_AND_EXPIRES_AT =
            "select payload_enc from conversation_focus where account_id=? and workspace_id=? and expires_at>?";
    private static final String DELETE_CONVERSATION_FOCUS_BY_ACCOUNT_ID_AND_WORKSPACE_ID =
            "delete from conversation_focus where account_id=? and workspace_id=?";
    private static final String LOCK_PAYLOAD_ENC_OF_CONVERSATION_FOCUS_BY_ACCOUNT_ID_AND_WORKSPACE_ID_AND_EXPIRES_AT =
            "select payload_enc from conversation_focus where account_id=? and workspace_id=? and expires_at>? for update";
    private static final String DELETE_CONVERSATION_FOCUS_BY_EXPIRES_AT =
            "delete from conversation_focus where expires_at<=?";

    private final JdbcTemplate db;

    public ConversationFocusRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Long countSpendingEntryByUserIdAndId(long uid, long id) {
        return db.queryForObject(COUNT_SPENDING_ENTRY_BY_USER_ID_AND_ID, Long.class, uid, id);
    }

    @Override
    public void findTById(String table, String marks, HashMap<Long,Instant> result, Object[] id) {
        db.query("select t.id,t.updated_at from "+table+" t join channel_account c on t.user_id=c.user_id "
                +"where t.id in ("+marks+") and c.id=?", rs->{
            result.put(rs.getLong(1),rs.getTimestamp(2).toInstant());
        }, id);
    }

    @Override
    public Long lockChannelAccountById(long account) {
        return db.queryForObject(LOCK_CHANNEL_ACCOUNT_BY_ID, Long.class, account);
    }

    @Override
    public int insertConversationFocus(long account, long workspace, String payloadEnc, long expires) {
        return db.update(INSERT_CONVERSATION_FOCUS, account, workspace, payloadEnc, expires);
    }

    @Override
    public List<String> findPayloadEncOfConversationFocusByAccountIdAndWorkspaceIdAndExpiresAt(long account, long workspace, long expiresAt) {
        return db.queryForList(FIND_PAYLOAD_ENC_OF_CONVERSATION_FOCUS_BY_ACCOUNT_ID_AND_WORKSPACE_ID_AND_EXPIRES_AT, String.class, account,
                workspace, expiresAt);
    }

    @Override
    public int deleteConversationFocusByAccountIdAndWorkspaceId(long account, long workspace) {
        return db.update(DELETE_CONVERSATION_FOCUS_BY_ACCOUNT_ID_AND_WORKSPACE_ID, account, workspace);
    }

    @Override
    public List<String> lockPayloadEncOfConversationFocusByAccountIdAndWorkspaceIdAndExpiresAt(long account, long workspace, long expiresAt) {
        return db.queryForList(LOCK_PAYLOAD_ENC_OF_CONVERSATION_FOCUS_BY_ACCOUNT_ID_AND_WORKSPACE_ID_AND_EXPIRES_AT, String.class, account,
                workspace, expiresAt);
    }

    @Override
    public int deleteConversationFocusByExpiresAt(long expiresAt) {
        return db.update(DELETE_CONVERSATION_FOCUS_BY_EXPIRES_AT, expiresAt);
    }
}
