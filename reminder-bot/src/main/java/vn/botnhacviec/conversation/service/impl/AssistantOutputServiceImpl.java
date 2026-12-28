package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;

import java.util.List;

@Service
public class AssistantOutputServiceImpl implements AssistantOutputService {

    private static final Logger log = LoggerFactory.getLogger(AssistantOutputServiceImpl.class);

    private final ConversationMemoryService conversationMemoryService;
    private final ShownItemMemoryService shownItemMemoryService;
    private final AccountGuardService guard;
    private final NoteService notes;

    public AssistantOutputServiceImpl(ConversationMemoryService conversationMemoryService, ShownItemMemoryService shownItemMemoryService,
            AccountGuardService guard,
                                      NoteService notes) {
        this.conversationMemoryService = conversationMemoryService;
        this.shownItemMemoryService = shownItemMemoryService;
        this.guard = guard;
        this.notes = notes;
    }

    @Override
    public AssistantService.Out open(ChatReply reply) {
        ChannelAdapter adapter = reply.adapter();
        String chatId = reply.chatId();
        Long accountId = reply.accountId();
        return new AssistantService.Out() {
            @Override
            public String scope() { return "chat-"+accountId; }
            @Override
            public void focusNotes(List<Long> ids) {
                conversationMemoryService.touchedNotes(accountId, ids);
                shownItemMemoryService.notes(accountId, ids);
            }

            @Override
            public void send(OutgoingMessage m) {
                if (!guard.chatLocked(accountId)) reply.send(m);
            }

            @Override
            public void sendPhoto(NoteView n, String caption) {
                if (guard.chatLocked(accountId)) return;
                try {
                    String ref = adapter.channel().name().equals(n.mediaChannel()) ? n.mediaRef() : null;
                    adapter.sendPhoto(chatId, ref, n.hasBackup() ? notes.readBackup(n).orElse(null) : null,
                            ItemActions.note(caption, n.id()));
                } catch (RuntimeException e) {
                    log.warn("Gửi ảnh #{} thất bại: {}", n.id(), e.getMessage());
                    send(OutgoingMessage.of(ConversationMessages.KHONG_GUI_LAI_DUOC_ANH.formatted(n.id())));
                }
            }
        };
    }
}
