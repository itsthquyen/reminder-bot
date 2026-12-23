package vn.botnhacviec.channel.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.telegram.TelegramDtos.CallbackQuery;
import vn.botnhacviec.channel.telegram.TelegramDtos.ChatMemberUpdated;
import vn.botnhacviec.channel.telegram.TelegramDtos.Message;
import vn.botnhacviec.channel.telegram.TelegramDtos.MessageEntity;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;
import vn.botnhacviec.channel.telegram.constants.TelegramApiClientPatterns;
import vn.botnhacviec.channel.telegram.constants.TelegramUpdateHandlerPatterns;
import vn.botnhacviec.conversation.service.ConversationService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Chuyển Update của Telegram thành {@link IncomingMessage} rồi giao cho {@link ConversationService}. */
public class TelegramUpdateHandler {

    private static final Logger log = LoggerFactory.getLogger(TelegramUpdateHandler.class);

    private final ConversationService conversation;

    public TelegramUpdateHandler(ConversationService conversation) {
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
        if (u.myChatMember() != null) {
            return botMembership(u.myChatMember());
        }
        if (u.callbackQuery() != null) {
            CallbackQuery cq = u.callbackQuery();
            if (cq.from() == null) {
                return Optional.empty();
            }
            Message m = cq.message();
            String chatId = m != null && m.chat() != null ? String.valueOf(m.chat().id()) : String.valueOf(cq.from().id());
            boolean priv = m == null || m.chat() == null || m.chat().isPrivate();
            return Optional.of(new IncomingMessage(Channel.TELEGRAM, String.valueOf(cq.from().id()), chatId, priv,
                    cq.from().displayName(), cq.from().username(), m == null || m.chat() == null ? null : m.chat().title(),
                    null, List.of(), cq.id(), cq.data() == null ? "" : cq.data(),
                    m == null ? null : String.valueOf(m.messageId()), m == null ? null : m.text(),
                    IncomingMessage.Event.CALLBACK));
        }
        Message m = u.message();
        if (m == null || m.from() == null || m.chat() == null || m.from().isBot()) {
            return Optional.empty();
        }
        boolean photo = m.photo() != null && !m.photo().isEmpty();
        boolean imageFile = m.document() != null && m.document().isImage();
        String text = photo || imageFile ? (m.caption() == null ? "" : m.caption()) : (m.text() == null ? "" : m.text());
        IncomingMessage in = new IncomingMessage(Channel.TELEGRAM, String.valueOf(m.from().id()),
                String.valueOf(m.chat().id()), m.chat().isPrivate(), m.from().displayName(), m.from().username(),
                m.chat().title(), text, photo ? List.of() : mentions(m, text), null, null, String.valueOf(u.updateId()), null,
                IncomingMessage.Event.MESSAGE).referring(m.messageId(),m.replyTo()==null?null:m.replyTo().messageId());
        // Ảnh: lấy kích cỡ lớn nhất (phần tử cuối)
        if(m.chat().isPrivate() && m.voice()!=null && m.voice().fileId()!=null)
            return Optional.of(in.withPhoto("voice:"+m.voice().fileId()));
        if(m.chat().isPrivate() && !imageFile && m.document()!=null && m.document().fileId()!=null &&
                m.document().fileName()!=null && TelegramUpdateHandlerPatterns.PDF_DOCX_XLSX_TXT.matcher(m.document().fileName()).matches()) {
            String filename=java.util.Base64.getUrlEncoder().encodeToString(m.document().fileName().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Optional.of(in.withPhoto("file:"+filename+":"+m.document().fileId()));
        }
        if (photo) return Optional.of(in.withPhoto(m.photo().getLast().fileId()));
        return Optional.of(imageFile ? in.withPhoto(TelegramApiClientPatterns.DOCUMENT + m.document().fileId()) : in);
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
