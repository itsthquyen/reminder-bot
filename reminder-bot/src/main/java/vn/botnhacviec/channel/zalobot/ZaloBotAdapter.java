package vn.botnhacviec.channel.zalobot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.zalobot.constants.ZaloBotConstants;

/**
 * Zalo Bot Platform. Không có nút bấm nên bot gửi “1 = Xong · 2 = …”.
 * Tài liệu không nói bot có được nhắn trước sau nhiều ngày im lặng hay không; bị từ chối thì chuyển kênh khác.
 */
public class ZaloBotAdapter implements ChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(ZaloBotAdapter.class);

    private final ZaloBotApiClient api;

    public ZaloBotAdapter(ZaloBotApiClient api) {
        this.api = api;
    }

    @Override
    public Channel channel() {
        return Channel.ZALO_BOT;
    }

    @Override
    public boolean supportsButtons() {
        return false;
    }

    @Override
    public void send(String chatId, OutgoingMessage message) {
        String text = message.plainText();
        // Tin dài thì cắt ở chỗ xuống dòng gần nhất, gửi thành nhiều tin
        while (!text.isEmpty()) {
            int end = Math.min(text.length(), ZaloBotConstants.MAX_TEXT);
            int line = end < text.length() ? text.lastIndexOf('\n', end) : -1;
            if (line > 0) end = line;
            else if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
            post(chatId, text.substring(0, end));
            text = text.substring(end).stripLeading();
        }
    }

    private void post(String chatId, String text) {
        try {
            api.sendMessage(chatId, text);
        } catch (ZaloBotApiException e) {
            throw new ChannelException(kind(e), e.getMessage(), e);
        }
    }

    private static ChannelException.Kind kind(ZaloBotApiException e) {
        if (e.isNetwork()) return ChannelException.Kind.TEMPORARY;
        return switch (e.code()) {
            case ZaloBotConstants.INTERNAL_ERROR, ZaloBotConstants.TIMED_OUT, ZaloBotConstants.MAINTENANCE -> ChannelException.Kind.TEMPORARY;
            case ZaloBotConstants.INVALID_CHAT -> ChannelException.Kind.BLOCKED;
            default -> ChannelException.Kind.PERMANENT;
        };
    }

    /** Không có nút để sửa nên gửi một tin ngắn xác nhận. */
    @Override
    public void acknowledge(IncomingMessage callback, String toast, String appendText) {
        try {
            send(callback.externalChatId(), OutgoingMessage.of(appendText != null ? appendText : toast));
        } catch (RuntimeException e) {
            log.debug("Zalo Bot: gửi xác nhận lỗi: {}", e.getMessage());
        }
    }

    @Override
    public boolean reachable() {
        try {
            api.accountName();
            return true;
        } catch (ZaloBotApiException e) {
            log.warn("Zalo Bot không trả lời: {}", e.getMessage());
            return false;
        }
    }
}
