package vn.botnhacviec.watch.repository;

import java.time.Instant;
import java.util.Optional;

/** Bảng backup_log do ops/backup.sh ghi. */
public interface BackupLogRepository {

    Optional<Instant> findLast();
}
