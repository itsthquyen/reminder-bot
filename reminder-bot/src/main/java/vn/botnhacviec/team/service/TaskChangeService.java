package vn.botnhacviec.team.service;

import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import java.time.Instant;
import java.util.Optional;

/** Giao, dời hạn, xong, hủy một việc nhóm và lời nhắc đi kèm. */
public interface TaskChangeService {

    TaskAssignment assign(Workspace ws, AppUser actor, AppUser assignee, String title, Instant deadline);

    Optional<Task> reschedule(Workspace ws,AppUser actor,long id,Instant expected,Instant deadline);

    ChangeOutcome change(long taskId, AppUser actor, Long workspaceId, boolean done);
}
