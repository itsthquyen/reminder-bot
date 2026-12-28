package vn.botnhacviec.team.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.service.TaskChangeService;
import vn.botnhacviec.team.service.GroupMembershipService;
import vn.botnhacviec.team.repository.TaskHistoryRepository;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.team.constants.TeamMessages;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class TaskChangeServiceImpl implements TaskChangeService {

    private final TaskHistoryRepository history;
    private final WorkspaceMemberRepository members;
    private final TaskRepository tasks;
    private final ReminderRepository reminders;
    private final ChannelAccountRepository accounts;
    private final TimeProvider time;
    private final GroupMembershipService membership;

    public TaskChangeServiceImpl(TaskHistoryRepository history, WorkspaceMemberRepository members, TaskRepository tasks,
            ReminderRepository reminders, ChannelAccountRepository accounts, TimeProvider time,
            GroupMembershipService membership) {
        this.history = history;
        this.members = members;
        this.tasks = tasks;
        this.reminders = reminders;
        this.accounts = accounts;
        this.time = time;
        this.membership = membership;
    }

    /** Nhắc người được giao trước hạn: 1 ngày và 2 giờ. */
    public static final List<Duration> REMIND_BEFORE = List.of(Duration.ofDays(1), Duration.ofHours(2));

    @Override
    @Transactional
    public TaskAssignment assign(Workspace ws, AppUser actor, AppUser assignee, String title, Instant deadline) {
        Instant now = time.now();
        membership.ensureMember(ws.getId(), assignee.getId(), WorkspaceMember.Role.MEMBER, now);
        Task t = tasks.save(new Task(ws.getId(), truncate(title), assignee.getId(), actor.getId(), deadline, now));
        history.record(t.getId(),actor.getId(),now,"-",deadline==null?t.getStatus():deadline);
        return new TaskAssignment(t, scheduleTask(ws,t,now));
    }

    @Override
    @Transactional
    public Optional<Task> reschedule(Workspace ws,AppUser actor,long id,Instant expected,Instant deadline) {
        var t=tasks.lockTask(id).filter(task->task.getWorkspaceId().equals(ws.getId())).orElse(null);
        var member=members.findByWorkspaceIdAndUserId(ws.getId(),actor.getId()).orElse(null);
        if(t==null || member==null || t.getStatus()!=Task.Status.TODO || t.getAssigneeId()==null ||
                !deadline.isAfter(time.now()) || !java.util.Objects.equals(expected,t.getDeadline()) ||
                (!actor.getId().equals(t.getCreatedBy()) && member.getRole()!=WorkspaceMember.Role.ADMIN &&
                        member.getRole()!=WorkspaceMember.Role.OWNER)) return Optional.empty();
        reminders.updateStatusForTask(id,Reminder.Status.PENDING,Reminder.Status.CANCELLED);
        history.record(id,actor.getId(),time.now(),t.getDeadline(),deadline);
        t.reschedule(deadline);
        scheduleTask(ws,t,time.now());
        return Optional.of(t);
    }

    private int scheduleTask(Workspace ws,Task t,Instant now) {
        Instant deadline=t.getDeadline();
        int count = 0;
        if (deadline != null) {
            Long target = accounts.findByUserIdOrderByPrimaryDescIdAsc(t.getAssigneeId()).stream()
                    .findFirst().map(ChannelAccount::getId).orElse(null);
            String content = TeamMessages.NHOM_2.formatted(t.getTitle(), ws.getName());
            for (Duration before : REMIND_BEFORE) {
                Instant fire = deadline.minus(before);
                if (fire.isAfter(now)) {
                    reminders.save(Reminder.forTask(ws.getId(), t.getAssigneeId(), target, content, deadline, fire,
                            (int) before.toMinutes(), t.getId(), now));
                    count++;
                }
            }
        }
        return count;
    }

    @Override
    public ChangeOutcome change(long taskId, AppUser actor, Long workspaceId, boolean done) {
        Optional<Task> found = tasks.lockTask(taskId)
                .filter(t -> workspaceId == null || t.getWorkspaceId().equals(workspaceId));
        if (found.isEmpty()) {
            return new ChangeOutcome.NotFound();
        }
        Task t = found.get();
        boolean admin = members.findByWorkspaceIdAndUserId(t.getWorkspaceId(), actor.getId())
                .map(m -> m.getRole() == WorkspaceMember.Role.OWNER || m.getRole() == WorkspaceMember.Role.ADMIN)
                .orElse(false);
        boolean allowed = admin || actor.getId().equals(t.getCreatedBy())
                || done && actor.getId().equals(t.getAssigneeId());
        if (!allowed) {
            return new ChangeOutcome.Forbidden();
        }
        if (t.getStatus() != Task.Status.TODO) {
            return new ChangeOutcome.AlreadyClosed(t);
        }
        if (done) {
            t.complete(time.now());
        } else {
            t.cancel();
        }
        reminders.updateStatusForTask(t.getId(), Reminder.Status.PENDING, Reminder.Status.CANCELLED);
        history.record(t.getId(),actor.getId(),time.now(),Task.Status.TODO,t.getStatus());
        return new ChangeOutcome.Ok(t);
    }

    private static String truncate(String s) {
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
