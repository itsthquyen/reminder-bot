package vn.botnhacviec.channel.zalo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;

import java.time.Duration;
import java.time.Instant;

/**
 * Cài đặt {@link ChannelAdapter} cho Zalo OA. Zalo không có nút bấm kiểu Telegram trong tin tư vấn,
 * nên {@link #supportsButtons()} = false: bot gửi "1 = Xong, 2 = +10 phút…" và hiểu khi người dùng trả lời số.
 */
public class ZaloAdapter implements ChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(ZaloAdapter.class);

    private final ZaloApiClient api;
    private final ZaloTokenService tokens;
    private final Duration window;

    public ZaloAdapter(ZaloApiClient api, ZaloTokenService tokens, Duration window) {
        this.api = api;
        this.tokens = tokens;
        this.window = window;
    }

    @Override
    public Channel channel() {
        return Channel.ZALO;
    }

    @Override
    public boolean supportsButtons() {
        return false;
    }

    @Override
    public java.util.Optional<byte[]> downloadPhoto(String photoRef) {
        return java.util.Optional.ofNullable(api.downloadImage(photoRef));
    }

    @Override
    public void send(String chatId, OutgoingMessage message) {
        try {
            api.sendText(tokens.accessToken(), chatId, message.plainText());
        } catch (ZaloApiException e) {
            throw new ChannelException(e.isNetwork() ? ChannelException.Kind.TEMPORARY : ChannelException.Kind.PERMANENT,
                    e.getMessage(), e);
        }
    }

    /** Không có nút để sửa → gửi một tin ngắn xác nhận. */
    @Override
    public void acknowledge(IncomingMessage callback, String toast, String appendText) {
        try {
            send(callback.externalChatId(), OutgoingMessage.of(appendText != null ? appendText : toast));
        } catch (RuntimeException e) {
            log.debug("Zalo: gửi xác nhận lỗi: {}", e.getMessage());
        }
    }

    /** Zalo chỉ cho OA nhắn tư vấn trong một khoảng thời gian sau lần cuối người dùng tương tác. */
    @Override
    public boolean canSendNow(ChannelAccount account, Instant now) {
        return ChannelAdapter.super.canSendNow(account, now)
                && account.getLastInboundAt() != null
                && account.getLastInboundAt().plus(window).isAfter(now);
    }
}
