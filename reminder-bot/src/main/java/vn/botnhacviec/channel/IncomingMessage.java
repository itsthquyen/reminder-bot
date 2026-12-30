package vn.botnhacviec.channel;

import java.util.List;

/**
 * Tin nhắn / sự kiện đến, đã quy về dạng chung cho mọi nền tảng.
 *
 * @param channel        nền tảng
 * @param externalUserId id người gửi phía nền tảng
 * @param externalChatId id cuộc trò chuyện (riêng hoặc nhóm)
 * @param privateChat    true nếu là chat riêng 1-1 với bot
 * @param displayName    tên hiển thị của người gửi
 * @param username       tên đăng nhập (vd @minh trên Telegram), có thể null
 * @param chatTitle      tên nhóm (chat nhóm), có thể null
 * @param text           nội dung chữ (null nếu là bấm nút / sự kiện)
 * @param mentions       những người được nhắc tên trong tin (vd "/giao @Nam …")
 * @param callbackId     id lượt bấm nút
 * @param callbackData   dữ liệu nút được bấm, vd "d:123"
 * @param messageId      id tin nhắn chứa nút (để sửa/gỡ nút)
 * @param messageText    nội dung tin nhắn chứa nút
 * @param event          loại sự kiện
 * @param photoRef       mã ảnh phía nền tảng nếu tin có ảnh (vd file_id Telegram); {@code text} là chú thích ảnh
 */
public record IncomingMessage(
        Channel channel,
        String externalUserId,
        String externalChatId,
        boolean privateChat,
        String displayName,
        String username,
        String chatTitle,
        String text,
        List<Mention> mentions,
        String callbackId,
        String callbackData,
        String messageId,
        String messageText,
        Event event,
        String photoRef,
        Long nativeId,
        Long replyTo
) {
    public IncomingMessage referring(Long nativeId,Long replyTo) {
        return new IncomingMessage(channel,externalUserId,externalChatId,privateChat,displayName,username,
                chatTitle,text,mentions,callbackId,callbackData,messageId,messageText,event,photoRef,nativeId,replyTo);
    }

    /** Tin không có ảnh. */
    public IncomingMessage(Channel channel, String externalUserId, String externalChatId, boolean privateChat,
                           String displayName, String username, String chatTitle, String text, List<Mention> mentions,
                           String callbackId, String callbackData, String messageId, String messageText, Event event) {
        this(channel, externalUserId, externalChatId, privateChat, displayName, username, chatTitle, text, mentions,
                callbackId, callbackData, messageId, messageText, event, null,null,null);
    }

    public boolean hasPhoto() {
        return photoRef != null;
    }

    public IncomingMessage withPhoto(String ref) {
        return new IncomingMessage(channel, externalUserId, externalChatId, privateChat, displayName, username,
                chatTitle, text, mentions, callbackId, callbackData, messageId, messageText, event, ref,nativeId,replyTo);
    }

    public enum Event {
        MESSAGE,
        /** Người dùng sửa một tin đã gửi; nativeId là mã của tin đó, text là nội dung mới. */
        EDITED,
        CALLBACK,
        /** Bot vừa được thêm vào nhóm. */
        BOT_ADDED,
        /** Bot bị xóa khỏi nhóm. */
        BOT_REMOVED,
        /** Người dùng vừa quan tâm/theo dõi (Zalo OA). */
        FOLLOW
    }

    /**
     * Một người được nhắc tên trong tin.
     *
     * @param offset         vị trí trong {@code text} (đơn vị char của Java)
     * @param length         độ dài đoạn nhắc tên
     * @param username       tên đăng nhập (khi nhắc bằng @username), có thể null
     * @param externalUserId id người dùng (khi nền tảng cho biết), có thể null
     * @param displayName    tên hiển thị, có thể null
     */
    public record Mention(int offset, int length, String username, String externalUserId, String displayName) {
    }

    public IncomingMessage {
        mentions = mentions == null ? List.of() : List.copyOf(mentions);
        event = event == null ? (callbackData != null ? Event.CALLBACK : Event.MESSAGE) : event;
    }

    public boolean isCallback() {
        return callbackData != null;
    }

    public static IncomingMessage text(Channel ch, String userId, String chatId, boolean privateChat,
                                       String name, String text) {
        return new IncomingMessage(ch, userId, chatId, privateChat, name, null, null, text, List.of(),
                null, null, null, null, Event.MESSAGE);
    }

    public static IncomingMessage callback(Channel ch, String userId, String chatId, String name,
                                           String callbackId, String data, String messageId, String messageText) {
        return new IncomingMessage(ch, userId, chatId, true, name, null, null, null, List.of(),
                callbackId, data, messageId, messageText, Event.CALLBACK);
    }

    public IncomingMessage withSourceId(String id) {
        return new IncomingMessage(channel, externalUserId, externalChatId, privateChat, displayName, username,
                chatTitle, text, mentions, callbackId, callbackData, id, messageText, event, photoRef,nativeId,replyTo);
    }

    public IncomingMessage withUsername(String u) {
        return new IncomingMessage(channel, externalUserId, externalChatId, privateChat, displayName, u, chatTitle,
                text, mentions, callbackId, callbackData, messageId, messageText, event, photoRef,nativeId,replyTo);
    }

    public IncomingMessage withGroup(String title, List<Mention> m) {
        return new IncomingMessage(channel, externalUserId, externalChatId, privateChat, displayName, username, title,
                text, m, callbackId, callbackData, messageId, messageText, event, photoRef,nativeId,replyTo);
    }

    public IncomingMessage withEvent(Event e) {
        return new IncomingMessage(channel, externalUserId, externalChatId, privateChat, displayName, username,
                chatTitle, text, mentions, callbackId, callbackData, messageId, messageText, e, photoRef,nativeId,replyTo);
    }

    public IncomingMessage asPrivate(boolean p) {
        return new IncomingMessage(channel, externalUserId, externalChatId, p, displayName, username,
                chatTitle, text, mentions, callbackId, callbackData, messageId, messageText, event, photoRef,nativeId,replyTo);
    }
}
