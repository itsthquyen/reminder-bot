package vn.botnhacviec.team.dto;

import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.user.domain.Workspace;

import java.time.Instant;
import java.util.List;

// ------------------------------------------------------------------ xem

public record TeamProgress(Workspace workspace, List<Task> open, List<Task> recentlyDone, Instant now) {
    public long overdue() {
        return open.stream().filter(t -> t.isOverdue(now)).count();
    }
}
