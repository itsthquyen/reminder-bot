package vn.botnhacviec.reminder.listener;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.user.dto.AccountsMerged;

/** Gộp tài khoản: chuyển lời nhắc sang tài khoản giữ lại. */
@Component
public class ReminderMergeListener {

    private final ReminderRepository repository;

    public ReminderMergeListener(ReminderRepository repository) {
        this.repository = repository;
    }

    @EventListener
    @Order(0)
    public void merged(AccountsMerged accounts) {
        repository.moveWorkspace(accounts.fromWorkspace(), accounts.toWorkspace());
        repository.moveUser(accounts.from(), accounts.to());
    }
}
