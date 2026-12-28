package vn.botnhacviec.conversation.listener;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.botnhacviec.conversation.repository.ChatLessonRepository;
import vn.botnhacviec.user.dto.AccountsMerged;

/** Gộp tài khoản: chuyển những câu đã dạy bot sang tài khoản giữ lại. */
@Component
public class LessonMergeListener {

    private final ChatLessonRepository repository;

    public LessonMergeListener(ChatLessonRepository repository) {
        this.repository = repository;
    }

    @EventListener
    @Order(0)
    public void merged(AccountsMerged accounts) {
        repository.moveUser(accounts.from(), accounts.to());
    }
}
