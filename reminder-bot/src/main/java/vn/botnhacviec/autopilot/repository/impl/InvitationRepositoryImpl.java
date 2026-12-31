package vn.botnhacviec.autopilot.repository.impl;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.autopilot.repository.InvitationRepository;

import java.time.LocalDate;

@Repository
public class InvitationRepositoryImpl implements InvitationRepository {

    private static final String COUNT = "select count(*) from autopilot_invite where user_id=?";
    private static final String INSERT = "insert into autopilot_invite(user_id,invited_on) values(?,?)";

    private final JdbcTemplate db;

    public InvitationRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public boolean claim(long userId, LocalDate day) {
        if (db.queryForObject(COUNT, Integer.class, userId) > 0) return false;
        try {
            return db.update(INSERT, userId, day) == 1;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }
}
