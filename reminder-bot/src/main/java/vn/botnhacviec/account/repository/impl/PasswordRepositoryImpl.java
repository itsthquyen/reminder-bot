package vn.botnhacviec.account.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.account.repository.PasswordRepository;

import java.security.*;
import java.time.*;
import java.util.*;

@Repository
public class PasswordRepositoryImpl implements PasswordRepository {

    private static final String UPDATE_WEB_PASSWORD_LOGIN_NAME_PASSWORD_HASH_BY_USER_ID =
            "update web_password set login_name=?,password_hash=? where user_id=?";
    private static final String INSERT_WEB_PASSWORD =
            "insert into web_password(login_name,password_hash,user_id) values (?,?,?)";
    private static final String FIND_WEB_PASSWORD_BY_LOGIN_NAME =
            "select user_id,password_hash from web_password where login_name=?";
    private static final String COUNT_WEB_PASSWORD_BY_USER_ID_AND_PASSWORD_HASH =
            "select count(*) from web_password where user_id=? and password_hash=?";
    private static final String FIND_LOGIN_NAME_OF_WEB_PASSWORD_BY_USER_ID =
            "select login_name from web_password where user_id=?";
    private static final String FIND_PASSWORD_HASH_OF_WEB_PASSWORD_BY_USER_ID =
            "select password_hash from web_password where user_id=?";
    private static final String DELETE_WEB_SESSION_BY_USER_ID_AND_TOKEN_HASH =
            "delete from web_session where user_id=? and token_hash<>?";
    private static final String DELETE_WEB_LOGIN_BY_USER_ID =
            "delete from web_login where user_id=?";
    private static final String UPDATE_WEB_SESSION_REMEMBER_DEVICE_BY_USER_ID_AND_TOKEN_HASH =
            "update web_session set remember_device=? where user_id=? and token_hash=?";

    private final JdbcTemplate db;

    public PasswordRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public int updateWebPasswordLoginNamePasswordHashByUserId(String name, String passwordHash, long uid) {
        return db.update(UPDATE_WEB_PASSWORD_LOGIN_NAME_PASSWORD_HASH_BY_USER_ID, name, passwordHash, uid);
    }

    @Override
    public int insertWebPassword(String name, String passwordHash, long uid) {
        return db.update(INSERT_WEB_PASSWORD, name, passwordHash, uid);
    }

    @Override
    public List<Map<String,Object>> findWebPasswordByLoginName(String name) {
        return db.queryForList(FIND_WEB_PASSWORD_BY_LOGIN_NAME, name);
    }

    @Override
    public Long countWebPasswordByUserIdAndPasswordHash(long uid, String stored) {
        return db.queryForObject(COUNT_WEB_PASSWORD_BY_USER_ID_AND_PASSWORD_HASH, Long.class, uid, stored);
    }

    @Override
    public List<String> findLoginNameOfWebPasswordByUserId(long uid) {
        return db.queryForList(FIND_LOGIN_NAME_OF_WEB_PASSWORD_BY_USER_ID, String.class, uid);
    }

    @Override
    public List<String> findPasswordHashOfWebPasswordByUserId(long uid) {
        return db.queryForList(FIND_PASSWORD_HASH_OF_WEB_PASSWORD_BY_USER_ID, String.class, uid);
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
    public int updateWebSessionRememberDeviceByUserIdAndTokenHash(boolean rememberDevice, long uid, String session) {
        return db.update(UPDATE_WEB_SESSION_REMEMBER_DEVICE_BY_USER_ID_AND_TOKEN_HASH, rememberDevice, uid, session);
    }
}
