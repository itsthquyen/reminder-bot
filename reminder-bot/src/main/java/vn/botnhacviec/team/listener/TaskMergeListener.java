package vn.botnhacviec.team.listener;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.user.dto.AccountsMerged;

/** Gộp tài khoản: việc nhóm đang giao chuyển sang tài khoản giữ lại. */
@Component
public class TaskMergeListener {

    private final TaskRepository repository;

    public TaskMergeListener(TaskRepository repository) {
        this.repository = repository;
    }

    @EventListener
    @Order(0)
    public void merged(AccountsMerged accounts) {
        repository.reassignAll(accounts.from(), accounts.to());
    }
}
