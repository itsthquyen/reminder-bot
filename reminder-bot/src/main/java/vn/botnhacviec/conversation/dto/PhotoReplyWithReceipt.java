package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;

import java.util.ArrayList;
import java.util.List;

/** Nơi trả lời khi vừa lưu ảnh: tin có nút Sửa, Xóa thì thêm nút Đọc hóa đơn. */
public record PhotoReplyWithReceipt(AssistantService.Out out) implements AssistantService.Out {

    @Override
    public void send(OutgoingMessage m) {
        if (m.buttons().isEmpty()) {
            out.send(m);
            return;
        }
        List<List<Button>> rows = new ArrayList<>();
        rows.add(List.of(new Button(ConversationMessages.READ_RECEIPT, ConversationWords.RECEIPT_BUTTON)));
        rows.addAll(m.buttons());
        out.send(new OutgoingMessage(m.text(), rows));
    }

    @Override
    public void sendPhoto(NoteView note, String caption) {
        out.sendPhoto(note, caption);
    }

    @Override
    public String scope() {
        return out.scope();
    }

    @Override
    public void focusNotes(List<Long> ids) {
        out.focusNotes(ids);
    }
}
