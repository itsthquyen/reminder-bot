package vn.botnhacviec.conversation.listener;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.user.dto.ContextForgotten;

/** Quên bài đang dạy dở. */
@Component
public class LessonContextListener {

    private final PhraseTeachingService service;

    public LessonContextListener(PhraseTeachingService service) {
        this.service = service;
    }

    @EventListener
    public void forgotten(ContextForgotten context) {
        context.accountIds().forEach(service::clear);
    }
}
