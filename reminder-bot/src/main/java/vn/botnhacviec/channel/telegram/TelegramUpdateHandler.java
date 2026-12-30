package vn.botnhacviec.channel.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.IncomingMessageHandler;
import vn.botnhacviec.channel.telegram.TelegramDtos.CallbackQuery;
import vn.botnhacviec.channel.telegram.TelegramDtos.ChatMemberUpdated;
import vn.botnhacviec.channel.telegram.TelegramDtos.Message;
import vn.botnhacviec.channel.telegram.TelegramDtos.MessageEntity;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;
import vn.botnhacviec.channel.telegram.constants.TelegramApiClientPatterns;
import vn.botnhacviec.channel.telegram.constants.TelegramUpdateHandlerPatterns;
import vn.botnhacviec.common.dto.Decision;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Chuyển Update của Telegram thành {@link IncomingMessage} rồi giao cho {@link IncomingMessageHandler}. */
public class TelegramUpdateHandler {

    private static final Logger log = LoggerFactory.getLogger(TelegramUpdateHandler.class);

    private final IncomingMessageHandler conversation;

    public TelegramUpdateHandler(IncomingMessageHandler conversation) {
        this.conversation = conversation;
    }

    public void handle(Update update) {
        try {
            toIncoming(update).ifPresent(conversation::handle);
        } catch (RuntimeException e) {
            log.error("Lỗi xử lý update {}", update.updateId(), e);
        }
    }

    public static Optional<IncomingMessage> toIncoming(Update u) {
        return Decision.firstOf(new UpdateReading(u), null,
                TelegramUpdateHandler::buttonOrMembership, TelegramUpdateHandler::pickMessage,
                TelegramUpdateHandler::readMessage, TelegramUpdateHandler::attachment);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class UpdateReading {
        private final Update u;
        private Message m;
        private boolean photo;
        private boolean imageFile;
        private IncomingMessage in;

        private UpdateReading(Update u) {
            this.u = u;
        }
    }

    /** Bấm nút, hoặc bot được thêm vào, bị xóa khỏi nhóm. */
    private static Decision<Optional<IncomingMessage>> buttonOrMembership(UpdateReading reading) {
        if (reading.u.myChatMember() != null) {
            return Decision.of(botMembership(reading.u.myChatMember()));
        }
        if (reading.u.callbackQuery() != null) {
            CallbackQuery cq = reading.u.callbackQuery();
            if (cq.from() == null) {
                return Decision.of(Optional.empty());
            }
            Message m = cq.message();
            String chatId = m != null && m.chat() != null ? String.valueOf(m.chat().id()) : String.valueOf(cq.from().id());
            boolean priv = m == null || m.chat() == null || m.chat().isPrivate();
            return Decision.of(Optional.of(new IncomingMessage(Channel.TELEGRAM, String.valueOf(cq.from().id()), chatId, priv,
                    cq.from().displayName(), cq.from().username(), m == null || m.chat() == null ? null : m.chat().title(),
                    null, List.of(), cq.id(), cq.data() == null ? "" : cq.data(),
                    m == null ? null : String.valueOf(m.messageId()), m == null ? null : m.text(),
                    IncomingMessage.Event.CALLBACK)));
        }
        return Decision.next();
    }

    /** Tin mới hoặc tin vừa được sửa, do người thật gửi. */
    private static Decision<Optional<IncomingMessage>> pickMessage(UpdateReading reading) {
        boolean edited = reading.u.message() == null && reading.u.editedMessage() != null;
        reading.m = edited ? reading.u.editedMessage() : reading.u.message();
        if (reading.m == null || reading.m.from() == null || reading.m.chat() == null || reading.m.from().isBot()) {
            return Decision.of(Optional.empty());
        }
        // Chỉ theo dõi việc sửa tin chữ trong chat riêng; sửa ảnh, vị trí, tin nhóm thì bỏ qua
        if (edited) return Decision.of(reading.m.chat().isPrivate() && reading.m.text() != null
                ? Optional.of(typed(reading, reading.m.text()).withEvent(IncomingMessage.Event.EDITED)) : Optional.empty());
        return Decision.next();
    }

    /** Tin chữ hoặc chú thích ảnh. */
    private static Decision<Optional<IncomingMessage>> readMessage(UpdateReading reading) {
        reading.photo = reading.m.photo() != null && !reading.m.photo().isEmpty();
        reading.imageFile = reading.m.document() != null && reading.m.document().isImage();
        String text = reading.photo || reading.imageFile ? (reading.m.caption() == null ? "" : reading.m.caption())
                : (reading.m.text() == null ? "" : reading.m.text());
        reading.in = typed(reading, text);
        return Decision.next();
    }

    private static IncomingMessage typed(UpdateReading reading, String text) {
        return new IncomingMessage(Channel.TELEGRAM, String.valueOf(reading.m.from().id()),
                String.valueOf(reading.m.chat().id()), reading.m.chat().isPrivate(), reading.m.from().displayName(), reading.m.from().username(),
                reading.m.chat().title(), text, reading.photo ? List.of() : mentions(reading.m, text), null, null, String.valueOf(reading.u.updateId()), null,
                IncomingMessage.Event.MESSAGE).referring(reading.m.messageId(),reading.m.replyTo()==null?null:reading.m.replyTo().messageId());
    }

    /** Giọng nói, tài liệu, ảnh. */
    private static Decision<Optional<IncomingMessage>> attachment(UpdateReading reading) {
        // Ảnh: lấy kích cỡ lớn nhất (phần tử cuối)
        if(reading.m.chat().isPrivate() && reading.m.voice()!=null && reading.m.voice().fileId()!=null)
            return Decision.of(Optional.of(reading.in.withPhoto("voice:"+reading.m.voice().fileId())));
        if(reading.m.chat().isPrivate() && !reading.imageFile && reading.m.document()!=null && reading.m.document().fileId()!=null &&
                reading.m.document().fileName()!=null && TelegramUpdateHandlerPatterns.PDF_DOCX_XLSX_TXT.matcher(reading.m.document().fileName()).matches()) {
            String filename=java.util.Base64.getUrlEncoder().encodeToString(reading.m.document().fileName().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Decision.of(Optional.of(reading.in.withPhoto("file:"+filename+":"+reading.m.document().fileId())));
        }
        if (reading.photo) return Decision.of(Optional.of(reading.in.withPhoto(reading.m.photo().getLast().fileId())));
        return Decision.of(Optional.of(reading.imageFile
                ? reading.in.withPhoto(TelegramApiClientPatterns.DOCUMENT + reading.m.document().fileId()) : reading.in));
    }

    /** Bot được thêm vào / bị xóa khỏi nhóm. */
    private static Optional<IncomingMessage> botMembership(ChatMemberUpdated cm) {
        if (cm.chat() == null || cm.chat().isPrivate() || cm.from() == null || cm.newChatMember() == null) {
            return Optional.empty();
        }
        boolean wasIn = cm.oldChatMember() != null && cm.oldChatMember().present();
        boolean isIn = cm.newChatMember().present();
        IncomingMessage.Event ev;
        if (!wasIn && isIn) {
            ev = IncomingMessage.Event.BOT_ADDED;
        } else if (wasIn && !isIn) {
            ev = IncomingMessage.Event.BOT_REMOVED;
        } else {
            return Optional.empty();
        }
        return Optional.of(new IncomingMessage(Channel.TELEGRAM, String.valueOf(cm.from().id()),
                String.valueOf(cm.chat().id()), false, cm.from().displayName(), cm.from().username(),
                cm.chat().title(), null, List.of(), null, null, null, null, ev));
    }

    private static List<Mention> mentions(Message m, String text) {
        if (m.entities() == null) {
            return List.of();
        }
        List<Mention> out = new ArrayList<>();
        for (MessageEntity e : m.entities()) {
            if (e.offset() < 0 || e.offset() + e.length() > text.length()) {
                continue;
            }
            if ("mention".equals(e.type())) {
                String username = text.substring(e.offset() + 1, e.offset() + e.length()); // bỏ "@"
                out.add(new Mention(e.offset(), e.length(), username, null, null));
            } else if ("text_mention".equals(e.type()) && e.user() != null && !e.user().isBot()) {
                out.add(new Mention(e.offset(), e.length(), e.user().username(), String.valueOf(e.user().id()),
                        e.user().displayName()));
            }
        }
        return out;
    }
}
