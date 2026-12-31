package vn.botnhacviec.channel;

import vn.botnhacviec.channel.constants.OutgoingMessageMessages;
import vn.botnhacviec.channel.domain.ChannelAccount;

import java.time.Instant;
import java.util.Optional;

/**
 * Cầu nối tới một nền tảng chat. Thêm nền tảng mới = viết thêm một lớp cài đặt interface này,
 * không phải sửa phần lõi nhắc việc.
 */
public interface ChannelAdapter {

    Channel channel();

    /** Gửi tin tới cuộc trò chuyện {@code chatId}. Lỗi thì ném {@link ChannelException}. */
    void send(String chatId, OutgoingMessage message);

    /**
     * Phản hồi lượt bấm nút: hiện thông báo ngắn {@code toast}, gỡ nút khỏi tin cũ và
     * (nếu có) nối thêm {@code appendText} vào cuối tin đó.
     */
    /** Phản hồi thao tác trên nút vẫn dùng lại được. */
    default void acknowledgeTap(IncomingMessage callback) {}

    default void acknowledge(IncomingMessage callback, String toast, String appendText) {
    }

    /**
     * Tài khoản này có đang nhắn riêng được không: chưa chặn bot, đã từng nhắn riêng với bot,
     * và (Zalo/Messenger) còn trong khung thời gian được phép.
     */
    default boolean canSendNow(ChannelAccount account, Instant now) {
        return !account.isBlocked() && account.isDmOpen();
    }

    /** Thay nội dung và nút của tin vừa được bấm. Nền tảng không sửa được tin cũ thì gửi tin mới. */
    default void refresh(IncomingMessage callback, OutgoingMessage message) {
        acknowledgeTap(callback);
        send(callback.externalChatId(), message);
    }

    /** Trả lời riêng người vừa bấm nút trong nhóm, cả nhóm không thấy. Không bảo đảm luôn tới nơi. */
    default void whisper(IncomingMessage callback, String text) {
        acknowledge(callback, text, null);
    }

    /** Hỏi thử nền tảng xem mã truy cập còn dùng được và mạng còn thông không. */
    default boolean reachable() {
        return true;
    }

    /** Nền tảng có nút bấm không. Không có → bot gửi "1 = …, 2 = …" và hiểu khi người dùng trả lời số. */
    default boolean supportsButtons() {
        return true;
    }

    /** Gửi một đoạn tiếng OGG. Nền tảng không hỗ trợ thì bỏ qua, vì phần chữ luôn được gửi trước. */
    default void sendVoice(String chatId, byte[] ogg) {
    }

    /** Gửi một tệp để người dùng mở bằng ứng dụng khác. False nếu nền tảng không gửi được tệp. */
    default boolean sendFile(String chatId, String name, byte[] data, String caption) {
        return false;
    }

    /** Tải ảnh người dùng gửi (theo mã ảnh của nền tảng). Empty nếu nền tảng không hỗ trợ / lỗi. */
    default Optional<byte[]> downloadPhoto(String photoRef) {
        return Optional.empty();
    }

    /**
     * Gửi lại một ảnh đã lưu. Ưu tiên dùng mã ảnh của nền tảng ({@code photoRef}, không phải tải lên lại);
     * không được thì tải lên từ bản sao lưu {@code backup}. Nền tảng không gửi được ảnh → chỉ gửi chú thích.
     */
    default void sendPhoto(String chatId, String photoRef, byte[] backup, OutgoingMessage message) {
        sendPhoto(chatId, photoRef, backup, message.text());
    }

    default void sendPhoto(String chatId, String photoRef, byte[] backup, String caption) {
        send(chatId, OutgoingMessage.of(caption + OutgoingMessageMessages.NO_PHOTO));
    }
}
