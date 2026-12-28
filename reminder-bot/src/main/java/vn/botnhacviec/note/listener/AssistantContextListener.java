package vn.botnhacviec.note.listener;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.dto.ContextForgotten;

/** Quên câu đang hỏi trợ lý. */
@Component
public class AssistantContextListener {

    private final AssistantService service;

    public AssistantContextListener(AssistantService service) {
        this.service = service;
    }

    @EventListener
    public void forgotten(ContextForgotten context) {
        service.clearMemory(context.userId());
    }
}
