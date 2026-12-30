package vn.botnhacviec.channel.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import vn.botnhacviec.channel.telegram.constants.TelegramDtosPatterns;

/** Các kiểu dữ liệu của Telegram Bot API (chỉ những trường bot cần). */
public final class TelegramDtos {

    private TelegramDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TgResponse<T>(
            boolean ok,
            T result,
            @JsonProperty("error_code") Integer errorCode,
            String description,
            ResponseParameters parameters) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResponseParameters(@JsonProperty("retry_after") Integer retryAfter) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Update(
            @JsonProperty("update_id") long updateId,
            Message message,
            @JsonProperty("callback_query") CallbackQuery callbackQuery,
            @JsonProperty("my_chat_member") ChatMemberUpdated myChatMember,
            @JsonProperty("edited_message") Message editedMessage) {

        public Update(long updateId, Message message, CallbackQuery callbackQuery, ChatMemberUpdated myChatMember) {
            this(updateId, message, callbackQuery, myChatMember, null);
        }

        public Update(long updateId, Message message, CallbackQuery callbackQuery) {
            this(updateId, message, callbackQuery, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(
            @JsonProperty("message_id") long messageId,
            User from,
            Chat chat,
            String text,
            java.util.List<MessageEntity> entities,
            java.util.List<PhotoSize> photo,
            String caption,
            Document document,
            @JsonProperty("reply_to_message") ReplyTarget replyTo, Voice voice) {
        public Message(long id,User from,Chat chat,String text,java.util.List<MessageEntity> entities,
                       java.util.List<PhotoSize> photo,String caption,Document document,ReplyTarget replyTo) {
            this(id,from,chat,text,entities,photo,caption,document,replyTo,null);
        }
        public Message(long id,User from,Chat chat,String text,java.util.List<MessageEntity> entities,
                       java.util.List<PhotoSize> photo,String caption,Document document) {
            this(id,from,chat,text,entities,photo,caption,document,null);
        }

        public Message(long id, User from, Chat chat, String text, java.util.List<MessageEntity> entities,
                       java.util.List<PhotoSize> photo, String caption) {
            this(id, from, chat, text, entities, photo, caption, null);
        }

        public Message(long messageId, User from, Chat chat, String text) {
            this(messageId, from, chat, text, null, null, null);
        }

        public Message(long messageId, User from, Chat chat, String text, java.util.List<MessageEntity> entities) {
            this(messageId, from, chat, text, entities, null, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Voice(@JsonProperty("file_id") String fileId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReplyTarget(@JsonProperty("message_id") long messageId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Document(@JsonProperty("file_id") String fileId,
                           @JsonProperty("mime_type") String mimeType,
                           @JsonProperty("file_name") String fileName) {
        public boolean isImage() {
            if (fileId == null || fileId.isBlank()) return false;
            if (mimeType == null || mimeType.isBlank() || mimeType.equalsIgnoreCase("application/octet-stream")) {
                return fileName != null && TelegramDtosPatterns.PNG_JPE_WEBP_GIF.matcher(fileName).matches();
            }
            return TelegramDtosPatterns.IMAGE_PNG_JPE_WEBP.matcher(mimeType).matches();
        }
    }

    /** Một kích cỡ của ảnh; Telegram gửi nhiều kích cỡ, cái cuối là lớn nhất. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PhotoSize(
            @JsonProperty("file_id") String fileId,
            @JsonProperty("file_unique_id") String fileUniqueId,
            int width,
            int height,
            @JsonProperty("file_size") Long fileSize) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TgFile(
            @JsonProperty("file_id") String fileId,
            @JsonProperty("file_path") String filePath,
            @JsonProperty("file_size") Long fileSize) {
    }

    /** Đoạn đặc biệt trong tin: "mention" (@username), "text_mention" (người không có username), "bot_command"… */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MessageEntity(String type, int offset, int length, User user) {
    }

    /** Trạng thái của bot trong một nhóm thay đổi (được thêm / bị xóa). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatMemberUpdated(
            Chat chat,
            User from,
            @JsonProperty("old_chat_member") ChatMember oldChatMember,
            @JsonProperty("new_chat_member") ChatMember newChatMember) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatMember(String status, User user) {
        public boolean present() {
            return "member".equals(status) || "administrator".equals(status) || "creator".equals(status)
                    || "restricted".equals(status);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Chat(long id, String type, String title) {
        public boolean isPrivate() {
            return "private".equals(type);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record User(
            long id,
            @JsonProperty("is_bot") boolean isBot,
            @JsonProperty("first_name") String firstName,
            @JsonProperty("last_name") String lastName,
            String username) {

        public String displayName() {
            String n = (firstName == null ? "" : firstName) + (lastName == null ? "" : " " + lastName);
            return n.isBlank() ? username : n.strip();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CallbackQuery(String id, User from, Message message, String data) {
    }
}
