package vn.botnhacviec.team.repository;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/** Nhật ký đổi trạng thái việc của nhóm. */
public interface TaskHistoryRepository {

    /** Ghi một lần đổi trạng thái. */
    void record(long task, long actor, Instant at, Object from, Object to);

    /** Các lần đổi của một việc, cũ trước mới sau. */
    List<String> read(long workspace, long task, ZoneId zone);
}
