package vn.botnhacviec.guard.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.guard.dto.ChannelLock;
import vn.botnhacviec.guard.repository.AccountGuardRepository;

import java.security.*;
import java.time.*;
import java.util.*;

@Repository
public class AccountGuardRepositoryImpl implements AccountGuardRepository {

    private static final String FIND_CHANNEL_ACCOUNT_BY_CHANNEL_AND_EXTERNAL_USER_ID =
            "select a.user_id,u.suspended,u.pin_hash is not null as secured,a.unlocked_until " +
                "from channel_account a join app_user u on a.user_id=u.id where a.channel=? and a.external_user_id=?";
    private static final String COUNT_APP_USER_BY_ID_AND_SUSPENDED =
            "select count(*) from app_user where id=? and suspended=false";
    private static final String FIND_CHANNEL_ACCOUNT_BY_USER_ID =
            "select channel,external_user_id from channel_account where user_id=?";
    private static final String COUNT_WEB_PASSWORD_BY_USER_ID =
            "select count(*) from web_password where user_id=?";
    private static final String COUNT_APP_USER_BY_ID_AND_PIN_HASH =
            "select count(*) from app_user where id=? and pin_hash is not null";
    private static final String COUNT_WEB_SESSION_BY_USER_ID_AND_TOKEN_HASH_AND_PIN_HASH =
            "select count(*) from web_session s join app_user u on u.id=s.user_id where s.user_id=? and token_hash=? and (u.pin_hash is "
            + "null or s.unlocked_until>?)";
    private static final String SUM_NOTE_BY_USER_ID =
            "select (select coalesce(sum(media_bytes),0) from note where user_id=?) + "
                +"(select coalesce(sum(d.file_size),0) from personal_document d join personal_item p on p.id=d.item_id where p.user_id=?)";
    private static final String INSERT_MEDIA_CLEANUP =
            "insert into media_cleanup(file_path) values (?)";
    private static final String FIND_FILE_PATH_OF_MEDIA_CLEANUP =
            "select file_path from media_cleanup";
    private static final String DELETE_MEDIA_CLEANUP_BY_FILE_PATH =
            "delete from media_cleanup where file_path=?";
    private static final String FIND_NOTE_BY_MEDIA_BYTES_AND_MEDIA_PATH =
            "select id,media_path from note where media_bytes=0 and media_path is not null";
    private static final String UPDATE_NOTE_MEDIA_BYTES_BY_ID =
            "update note set media_bytes=? where id=?";
    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String UPDATE_CHANNEL_ACCOUNT_UNLOCKED_UNTIL_BY_USER_ID_AND_CHANNEL =
            "update channel_account set unlocked_until=? where user_id=? and channel='TELEGRAM'";
    private static final String DELETE_CONVERSATION_FOCUS_BY_USER_ID =
            "delete from conversation_focus where account_id in (select id from channel_account where user_id=?)";
    private static final String DELETE_PENDING_CHOICE_BY_USER_ID =
            "delete from pending_choice where account_id in (select id from channel_account where user_id=?)";
    private static final String DELETE_PERSONAL_CONTEXT_BY_USER_ID =
            "delete from personal_context where user_id=?";
    private static final String DELETE_FINANCE_PROPOSAL_BY_USER_ID =
            "delete from finance_proposal where user_id=?";
    private static final String DELETE_FINANCE_SESSION_BY_USER_ID =
            "delete from finance_session where user_id=?";
    private static final String UPDATE_FINANCE_RECEIPT_NEXT_ATTEMPT_BY_USER_ID =
            "update finance_receipt set next_attempt=null where user_id=?";
    private static final String UPDATE_WEB_SESSION_UNLOCKED_UNTIL_REMEMBER_DEVICE_BY_USER_ID =
            "update web_session set unlocked_until=0,remember_device=false where user_id=?";
    private static final String UPDATE_CHANNEL_ACCOUNT_UNLOCKED_UNTIL_BY_USER_ID_AND_CHANNEL2 =
            "update channel_account set unlocked_until=0 where user_id=? and channel<>'TELEGRAM'";
    private static final String FIND_APP_USER_BY_ID =
            "select pin_hash,pin_failures,pin_retry_at from app_user where id=?";
    private static final String UPDATE_APP_USER_PIN_FAILURES_PIN_RETRY_AT_BY_ID =
            "update app_user set pin_failures=?,pin_retry_at=? where id=?";
    private static final String UPDATE_APP_USER_PIN_FAILURES_PIN_RETRY_AT_BY_ID2 =
            "update app_user set pin_failures=0,pin_retry_at=0 where id=?";
    private static final String UPDATE_APP_USER_PIN_HASH_BY_ID =
            "update app_user set pin_hash=? where id=?";
    private static final String DELETE_WEB_SESSION_BY_USER_ID_AND_TOKEN_HASH =
            "delete from web_session where user_id=? and token_hash<>?";
    private static final String DELETE_WEB_LOGIN_BY_USER_ID =
            "delete from web_login where user_id=?";
    private static final String DELETE_LINK_CODE_BY_USER_ID =
            "delete from link_code where user_id=?";
    private static final String UPDATE_WEB_SESSION_UNLOCKED_UNTIL_BY_USER_ID_AND_TOKEN_HASH =
            "update web_session set unlocked_until=case when remember_device then ? else ? end where user_id=? and token_hash=?";
    private static final String UPDATE_CHANNEL_ACCOUNT_UNLOCKED_UNTIL_BY_USER_ID_AND_CHANNEL_AND_DM_OPEN =
            "update channel_account set unlocked_until=? where user_id=? and channel=? and dm_open=true";
    private static final String UPDATE_APP_USER_SUSPENDED_BY_ID =
            "update app_user set suspended=? where id=?";
    private static final String DELETE_PENDING_CHOICE_BY_USER_ID2 =
            "delete from pending_choice where account_id in (select id from channel_account where user_id=?)";
    private static final String DELETE_SHARE_LINK_BY_CREATED_BY =
            "delete from share_link where created_by=?";

    private static final String FIND_USER_IDS = "select user_id from channel_account where channel=? and external_user_id=?";

    private final JdbcTemplate db;

    public AccountGuardRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<Map<String,Object>> findChannelAccountByChannelAndExternalUserId(String channel, String externalUserId) {
        return db.queryForList(FIND_CHANNEL_ACCOUNT_BY_CHANNEL_AND_EXTERNAL_USER_ID, channel, externalUserId);
    }

    @Override
    public Long countAppUserByIdAndSuspended(long id) {
        return db.queryForObject(COUNT_APP_USER_BY_ID_AND_SUSPENDED, Long.class, id);
    }

    @Override
    public List<Long> findUserIds(String channel, String externalUserId) {
        return db.queryForList(FIND_USER_IDS, Long.class, channel, externalUserId);
    }

    @Override
    public List<Map<String,Object>> findChannelAccountByUserId(long id) {
        return db.queryForList(FIND_CHANNEL_ACCOUNT_BY_USER_ID, id);
    }

    @Override
    public Long countWebPasswordByUserId(long id) {
        return db.queryForObject(COUNT_WEB_PASSWORD_BY_USER_ID, Long.class, id);
    }

    @Override
    public Long countAppUserByIdAndPinHash(long id) {
        return db.queryForObject(COUNT_APP_USER_BY_ID_AND_PIN_HASH, Long.class, id);
    }

    @Override
    public Long countWebSessionByUserIdAndTokenHashAndPinHash(long id, String hash, long unlockedUntil) {
        return db.queryForObject(COUNT_WEB_SESSION_BY_USER_ID_AND_TOKEN_HASH_AND_PIN_HASH, Long.class, id, hash, unlockedUntil);
    }

    @Override
    public Long sumNoteByUserId(long uid) {
        return db.queryForObject(SUM_NOTE_BY_USER_ID, Long.class, uid, uid);
    }

    @Override
    public int insertMediaCleanup(String path) {
        return db.update(INSERT_MEDIA_CLEANUP, path);
    }

    @Override
    public List<String> findFilePathOfMediaCleanup() {
        return db.queryForList(FIND_FILE_PATH_OF_MEDIA_CLEANUP, String.class);
    }

    @Override
    public int deleteMediaCleanupByFilePath(String file) {
        return db.update(DELETE_MEDIA_CLEANUP_BY_FILE_PATH, file);
    }

    @Override
    public List<Map<String,Object>> findNoteByMediaBytesAndMediaPath() {
        return db.queryForList(FIND_NOTE_BY_MEDIA_BYTES_AND_MEDIA_PATH);
    }

    @Override
    public int updateNoteMediaBytesById(int mediaBytes, Object id) {
        return db.update(UPDATE_NOTE_MEDIA_BYTES_BY_ID, mediaBytes, id);
    }

    @Override
    public Long lockAppUserById(long id) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, id);
    }

    @Override
    public int updateChannelAccountUnlockedUntilByUserIdAndChannel(long MANUAL_LOCK, long uid) {
        return db.update(UPDATE_CHANNEL_ACCOUNT_UNLOCKED_UNTIL_BY_USER_ID_AND_CHANNEL, MANUAL_LOCK, uid);
    }

    @Override
    public int deleteConversationFocusByUserId(long uid) {
        return db.update(DELETE_CONVERSATION_FOCUS_BY_USER_ID, uid);
    }

    @Override
    public int deletePendingChoiceByUserId(long uid) {
        return db.update(DELETE_PENDING_CHOICE_BY_USER_ID, uid);
    }

    @Override
    public int deletePersonalContextByUserId(long uid) {
        return db.update(DELETE_PERSONAL_CONTEXT_BY_USER_ID, uid);
    }

    @Override
    public int deleteFinanceProposalByUserId(long uid) {
        return db.update(DELETE_FINANCE_PROPOSAL_BY_USER_ID, uid);
    }

    @Override
    public int deleteFinanceSessionByUserId(long uid) {
        return db.update(DELETE_FINANCE_SESSION_BY_USER_ID, uid);
    }

    @Override
    public int updateFinanceReceiptNextAttemptByUserId(long uid) {
        return db.update(UPDATE_FINANCE_RECEIPT_NEXT_ATTEMPT_BY_USER_ID, uid);
    }

    @Override
    public int updateWebSessionUnlockedUntilRememberDeviceByUserId(long uid) {
        return db.update(UPDATE_WEB_SESSION_UNLOCKED_UNTIL_REMEMBER_DEVICE_BY_USER_ID, uid);
    }

    @Override
    public int updateChannelAccountUnlockedUntilByUserIdAndChannel2(long uid) {
        return db.update(UPDATE_CHANNEL_ACCOUNT_UNLOCKED_UNTIL_BY_USER_ID_AND_CHANNEL2, uid);
    }

    @Override
    public Map<String,Object> findAppUserById(long uid) {
        return db.queryForMap(FIND_APP_USER_BY_ID, uid);
    }

    @Override
    public int updateAppUserPinFailuresPinRetryAtById(int pinFailures, long pinRetryAt, long uid) {
        return db.update(UPDATE_APP_USER_PIN_FAILURES_PIN_RETRY_AT_BY_ID, pinFailures, pinRetryAt, uid);
    }

    @Override
    public int updateAppUserPinFailuresPinRetryAtById2(long uid) {
        return db.update(UPDATE_APP_USER_PIN_FAILURES_PIN_RETRY_AT_BY_ID2, uid);
    }

    @Override
    public int updateAppUserPinHashById(String pinHash, long uid) {
        return db.update(UPDATE_APP_USER_PIN_HASH_BY_ID, pinHash, uid);
    }

    @Override
    public int deleteWebSessionByUserIdAndTokenHash(long uid, String session) {
        return db.update(DELETE_WEB_SESSION_BY_USER_ID_AND_TOKEN_HASH, uid, session);
    }

    @Override
    public int deleteWebLoginByUserId(long uid) {
        return db.update(DELETE_WEB_LOGIN_BY_USER_ID, uid);
    }

    @Override
    public int deleteLinkCodeByUserId(long uid) {
        return db.update(DELETE_LINK_CODE_BY_USER_ID, uid);
    }

    @Override
    public int updateWebSessionUnlockedUntilByUserIdAndTokenHash(long value, long value2, long uid, String hash) {
        return db.update(UPDATE_WEB_SESSION_UNLOCKED_UNTIL_BY_USER_ID_AND_TOKEN_HASH, value, value2, uid, hash);
    }

    @Override
    public int updateChannelAccountUnlockedUntilByUserIdAndChannelAndDmOpen(long until, long uid, String channel) {
        return db.update(UPDATE_CHANNEL_ACCOUNT_UNLOCKED_UNTIL_BY_USER_ID_AND_CHANNEL_AND_DM_OPEN, until, uid, channel);
    }

    @Override
    public int updateAppUserSuspendedById(boolean value, long id) {
        return db.update(UPDATE_APP_USER_SUSPENDED_BY_ID, value, id);
    }

    @Override
    public int deleteWhereByUserId(String table, long id) {
        return db.update("delete from "+table+" where user_id=?", id);
    }

    @Override
    public int deletePendingChoiceByUserId2(long id) {
        return db.update(DELETE_PENDING_CHOICE_BY_USER_ID2, id);
    }

    @Override
    public int deleteShareLinkByCreatedBy(long id) {
        return db.update(DELETE_SHARE_LINK_BY_CREATED_BY, id);
    }

    @Override
    public List<ChannelLock> findChannelLock(long accountId) {
        return db.query("select a.channel,a.unlocked_until,u.pin_hash is not null as secured from channel_account a join app_user u on "
                + "u.id=a.user_id where a.id=? and u.suspended=false",
                (rs, i) -> new ChannelLock(rs.getString(1), rs.getLong(2), rs.getBoolean(3)), accountId);
    }
}
