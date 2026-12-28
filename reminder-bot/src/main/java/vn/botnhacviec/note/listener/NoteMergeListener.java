package vn.botnhacviec.note.listener;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.botnhacviec.note.repository.NoteRepository;
import vn.botnhacviec.user.dto.AccountsMerged;

/** Gộp tài khoản: chuyển ghi chú sang tài khoản giữ lại. */
@Component
public class NoteMergeListener {

    private final NoteRepository repository;

    public NoteMergeListener(NoteRepository repository) {
        this.repository = repository;
    }

    @EventListener
    @Order(0)
    public void merged(AccountsMerged accounts) {
        repository.moveUser(accounts.from(), accounts.to());
    }
}
