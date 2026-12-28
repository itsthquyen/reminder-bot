package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.PhotoRecallService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.user.dto.UserContext;

import java.util.List;
import java.util.Optional;

@Service
public class PhotoRecallServiceImpl implements PhotoRecallService {

    private final ShownItemMemoryService shown;
    private final NoteService notes;

    public PhotoRecallServiceImpl(ShownItemMemoryService shown, NoteService notes) {
        this.shown = shown;
        this.notes = notes;
    }

    @Override
    public boolean byOrder(UserContext context, String folded, AssistantService.Out out, ChatReply reply) {
        if (!ConversationPatterns.XEM_GUI_LAI_ANH.matcher(folded).matches()) return false;
        String ordinal = folded.substring(folded.lastIndexOf(' ') + 1);
        int index = switch (ordinal) {
            case ConversationWords.NHAT -> 1;
            case ConversationWords.HAI -> 2;
            case ConversationWords.BA -> 3;
            default -> Integer.parseInt(ordinal);
        };
        var photo = shown.photo(context.account().getId(), index).flatMap(id -> notes.find(context.user().getId(), id)).filter(NoteView::isPhoto);
        send(photo, ConversationMessages.ANH, ConversationMessages.KHONG_CO_ANH_VI_TRI, out, reply);
        return true;
    }

    @Override
    public void latest(UserContext context, AssistantService.Out out, ChatReply reply) {
        send(notes.latestPhoto(context.user().getId()), ConversationMessages.ANH_DA_LUU_GAN_NHAT, ConversationMessages.MINH_CHUA_LUU_ANH_NAO, out, reply);
    }

    private static void send(Optional<NoteView> photo, String caption, String nothing, AssistantService.Out out, ChatReply reply) {
        if (photo.isEmpty()) {
            reply.send(ReplyBuilder.text(nothing));
            return;
        }
        out.focusNotes(List.of(photo.get().id()));
        out.sendPhoto(photo.get(), caption.formatted(photo.get().id()));
    }
}
