package vn.botnhacviec.account.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.account.repository.PersonalDataRepository;

import java.io.*;
import java.time.*;
import java.util.*;
import java.util.zip.*;

@Repository
public class PersonalDataRepositoryImpl implements PersonalDataRepository {

    /** Tên mục trong file xuất → câu truy vấn. Bảng của các tính năng mới nằm ở PersonalTables. */
    private static final Map<String, String> EXPORT_SQL = new LinkedHashMap<>();

    static {
        EXPORT_SQL.put("login", "select login_name from web_password where user_id=?");
        EXPORT_SQL.put("profile", "select id,display_name,email,timezone,digest_time,quiet_from,quiet_to,created_at from app_user where id=?");
        EXPORT_SQL.put("channels", "select channel,external_user_id,username,created_at,last_inbound_at from channel_account where user_id=?");
        EXPORT_SQL.put("reminders", "select id,debt_id,content,source_text,event_at,fire_at,recurrence,status,created_at from reminder where user_id=?");
        EXPORT_SQL.put("conversationFeedback", "select observed_on,reason,occurrences from conversation_feedback where user_id=?");
        EXPORT_SQL.put("organizer", "select * from personal_item where user_id=?");
        EXPORT_SQL.put("organizerEvents", "select e.* from personal_event e join personal_item p on e.item_id=p.id where p.user_id=?");
        EXPORT_SQL.put("documents",
                "select d.item_id,d.file_size,d.media_type from personal_document d join personal_item p on d.item_id=p.id where p.user_id=?");
        EXPORT_SQL.put("budgets", "select id,month_start,category,amount from finance_budget where user_id=?");
        EXPORT_SQL.put("categoryRules", "select id,phrase_enc,category from finance_rule where user_id=?");
        EXPORT_SQL.put("wallets", "select id,name_enc,opening,is_default,archived from finance_wallet where user_id=?");
        EXPORT_SQL.put("transfers", "select id,source_id,destination_id,amount,booked_on from wallet_transfer where user_id=?");
        EXPORT_SQL.put("sharedBills", "select id,wallet_id,trip_id,label_enc,booked_on,total,own_share,reversed_at from shared_bill where user_id=?");
        EXPORT_SQL.put("debts",
                "select id,creditor_enc,receivable,case when closed then 0 else amount end as amount,closed from personal_debt where user_id=?");
        EXPORT_SQL.put("debtEvents",
                "select id,debt_id,kind,before_vnd,after_vnd,paid,occurred_on,reversal_of,wallet_id,bill_id from debt_event where user_id=?");
        EXPORT_SQL.put("allocations", "select entry_id,label_enc,amount,remainder from spending_part where user_id=?");
        EXPORT_SQL.put("trips", "select id,title_enc,active from spending_trip where user_id=?");
        EXPORT_SQL.put("transactions",
                "select id,trip_id,spent_on,amount,is_income,refund_of,category_override,label_enc,wallet_id,bill_id,transfer_id from "
                + "spending_entry where user_id=?");
        EXPORT_SQL.put("lessons", "select id,trigger_enc,meaning_enc from chat_lesson where user_id=?");
        EXPORT_SQL.put("sharedPhrases", "select id,phrase_enc,created_at from shared_phrase where user_id=?");
        EXPORT_SQL.put("memberships", "select workspace_id,role,joined_at from workspace_member where user_id=?");
        EXPORT_SQL.put("workspaces", "select id,name,type,plan,created_at from workspace where owner_id=?");
        EXPORT_SQL.put("tasks", "select id,title,status,deadline,created_at from task where ? in (created_by,assignee_id)");
        EXPORT_SQL.put("payments", "select id,code,amount,status,created_at,paid_at from payment where user_id=?");
        EXPORT_SQL.put("deliveries", "select reminder_id,sent_at,success from delivery_log where reminder_id in (select id from reminder where user_id=?)");
    }

    private static final String FIND_PERSONAL_DOCUMENT_BY_USER_ID =
            "select d.item_id,d.data_enc,p.title_enc from personal_document d join personal_item p on p.id=d.item_id where p.user_id=?";
    private static final String FIND_MEDIA_PATH_OF_NOTE_BY_USER_ID_AND_MEDIA_PATH =
            "select media_path from note where user_id=? and media_path is not null";
    private static final String DELETE_DELIVERY_LOG_BY_USER_ID =
            "delete from delivery_log where reminder_id in (select id from reminder where user_id=?) or account_id in (select id from "
            + "channel_account where user_id=?)";
    private static final String DELETE_PENDING_CHOICE_BY_USER_ID =
            "delete from pending_choice where account_id in (select id from channel_account where user_id=?)";
    private static final String DELETE_SHARE_LINK_BY_CREATED_BY =
            "delete from share_link where created_by=?";
    private static final String UPDATE_TASK_ASSIGNEE_ID_BY_ASSIGNEE_ID =
            "update task set assignee_id=null where assignee_id=?";
    private static final String FIND_WORKSPACE_BY_OWNER_ID =
            "select id from workspace where owner_id=?";
    private static final String FIND_USER_ID_OF_WORKSPACE_MEMBER_BY_WORKSPACE_ID =
            "select user_id from workspace_member where workspace_id=? order by joined_at,user_id";
    private static final String UPDATE_WORKSPACE_OWNER_ID_BY_ID =
            "update workspace set owner_id=? where id=?";
    private static final String UPDATE_WORKSPACE_MEMBER_ROLE_BY_WORKSPACE_ID_AND_USER_ID =
            "update workspace_member set role='OWNER' where workspace_id=? and user_id=?";
    private static final String DELETE_SHARE_LINK_BY_WORKSPACE_ID =
            "delete from share_link where workspace_id=?";
    private static final String DELETE_WORKSPACE_CHAT_BY_WORKSPACE_ID =
            "delete from workspace_chat where workspace_id=?";
    private static final String DELETE_TASK_BY_WORKSPACE_ID =
            "delete from task where workspace_id=?";
    private static final String DELETE_WORKSPACE_BY_ID =
            "delete from workspace where id=?";
    private static final String COUNT_TASK_BY_CREATED_BY =
            "select count(*) from task where created_by=?";
    private static final String FIND_DISPLAY_NAME =
            "select display_name from app_user where id=?";
    private static final String DELETE_APP_USER_BY_ID =
            "delete from app_user where id=?";

    private final JdbcTemplate db;

    public PersonalDataRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<Map<String,Object>> findPersonalDocumentByUserId(long uid) {
        return db.queryForList(FIND_PERSONAL_DOCUMENT_BY_USER_ID, uid);
    }

    @Override
    public List<String> findMediaPathOfNoteByUserIdAndMediaPath(long uid) {
        return db.queryForList(FIND_MEDIA_PATH_OF_NOTE_BY_USER_ID_AND_MEDIA_PATH, String.class, uid);
    }

    @Override
    public int deleteDeliveryLogByUserId(long uid) {
        return db.update(DELETE_DELIVERY_LOG_BY_USER_ID, uid, uid);
    }

    @Override
    public int deletePendingChoiceByUserId(long uid) {
        return db.update(DELETE_PENDING_CHOICE_BY_USER_ID, uid);
    }

    @Override
    public int deleteShareLinkByCreatedBy(long uid) {
        return db.update(DELETE_SHARE_LINK_BY_CREATED_BY, uid);
    }

    @Override
    public int deleteWhereByUserId(String table, long uid) {
        return db.update("delete from "+table+" where user_id=?", uid);
    }

    @Override
    public int updateTaskAssigneeIdByAssigneeId(long uid) {
        return db.update(UPDATE_TASK_ASSIGNEE_ID_BY_ASSIGNEE_ID, uid);
    }

    @Override
    public List<Long> findWorkspaceByOwnerId(long uid) {
        return db.queryForList(FIND_WORKSPACE_BY_OWNER_ID, Long.class, uid);
    }

    @Override
    public List<Long> findUserIdOfWorkspaceMemberByWorkspaceId(long ws) {
        return db.queryForList(FIND_USER_ID_OF_WORKSPACE_MEMBER_BY_WORKSPACE_ID, Long.class, ws);
    }

    @Override
    public int updateWorkspaceOwnerIdById(long owner, long ws) {
        return db.update(UPDATE_WORKSPACE_OWNER_ID_BY_ID, owner, ws);
    }

    @Override
    public int updateWorkspaceMemberRoleByWorkspaceIdAndUserId(long ws, long owner) {
        return db.update(UPDATE_WORKSPACE_MEMBER_ROLE_BY_WORKSPACE_ID_AND_USER_ID, ws, owner);
    }

    @Override
    public int deleteShareLinkByWorkspaceId(long ws) {
        return db.update(DELETE_SHARE_LINK_BY_WORKSPACE_ID, ws);
    }

    @Override
    public int deleteWorkspaceChatByWorkspaceId(long ws) {
        return db.update(DELETE_WORKSPACE_CHAT_BY_WORKSPACE_ID, ws);
    }

    @Override
    public int deleteTaskByWorkspaceId(long ws) {
        return db.update(DELETE_TASK_BY_WORKSPACE_ID, ws);
    }

    @Override
    public int deleteWorkspaceById(long ws) {
        return db.update(DELETE_WORKSPACE_BY_ID, ws);
    }

    @Override
    public Long countTaskByCreatedBy(long uid) {
        return db.queryForObject(COUNT_TASK_BY_CREATED_BY, Long.class, uid);
    }

    @Override
    public String findDisplayName(long uid) {
        return db.queryForObject(FIND_DISPLAY_NAME, String.class, uid);
    }

    @Override
    public int deleteAppUserById(long uid) {
        return db.update(DELETE_APP_USER_BY_ID, uid);
    }

    @Override
    public Map<String,List<Map<String,Object>>> exportRows(long uid) {
        var out = new LinkedHashMap<String, List<Map<String, Object>>>();
        EXPORT_SQL.forEach((section, sql) -> out.put(section, db.queryForList(sql, uid)));
        return out;
    }

    @Override
    public void anonymizeUser(long uid, String replacementName) {
        db.update("update app_user set display_name=?,email=null,timezone='UTC',digest_time=null,quiet_from=null,quiet_to=null,"
                + "last_digest_on=null,pin_hash=null,pin_failures=0,pin_retry_at=0,suspended=false,created_at=current_timestamp where "
                + "id=?", replacementName, uid);
    }
}
