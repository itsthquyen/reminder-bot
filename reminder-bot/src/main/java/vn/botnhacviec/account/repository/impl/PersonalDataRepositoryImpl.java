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

    private static final String FIND_PERSONAL_DOCUMENT_BY_USER_ID =
            "select d.item_id,d.data_enc,p.title_enc from personal_document d join personal_item p on p.id=d.item_id where p.user_id=?";
    private static final String FIND_MEDIA_PATH_OF_NOTE_BY_USER_ID_AND_MEDIA_PATH =
            "select media_path from note where user_id=? and media_path is not null";
    private static final String DELETE_DELIVERY_LOG_BY_USER_ID =
            "delete from delivery_log where reminder_id in (select id from reminder where user_id=?) or account_id in (select id from channel_account where user_id=?)";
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
    public int deleteAppUserById(long uid) {
        return db.update(DELETE_APP_USER_BY_ID, uid);
    }
}
