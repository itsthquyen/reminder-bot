package vn.botnhacviec.watch.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.watch.repository.BackupLogRepository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public class BackupLogRepositoryImpl implements BackupLogRepository {

    private static final String FIND_LAST = "select max(finished_at) from backup_log";

    private final JdbcTemplate db;

    public BackupLogRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Optional<Instant> findLast() {
        return Optional.ofNullable(db.queryForObject(FIND_LAST, OffsetDateTime.class)).map(OffsetDateTime::toInstant);
    }
}
