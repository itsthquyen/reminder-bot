package vn.botnhacviec.channel.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.telegram.constants.TelegramAdapterMessages;
import vn.botnhacviec.common.constants.HttpCodes;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Cài đặt {@link ChannelAdapter} cho Telegram. */
public class TelegramAdapter implements ChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(TelegramAdapter.class);
    /** Telegram giới hạn 4096 ký tự/tin. */
    private static final int MAX_TEXT = 4000;

    private final TelegramApiClient api;

    public TelegramAdapter(TelegramApiClient api) {
        this.api = api;
    }

    @Override
    public Channel channel() {
        return Channel.TELEGRAM;
    }

    @Override
    public void send(String chatId, OutgoingMessage message) {
        String text = message.text().length() > MAX_TEXT ? message.text().substring(0, MAX_TEXT) + "…" : message.text();
        String link = message.dashboardLink();
        if (link != null) {
            boolean local = localLink(link);
            String hint = local ? TelegramAdapterMessages.BAM_SAO_CHEP_LIEN_KET
                    : TelegramAdapterMessages.BAM_MO_DASHBOARD_DE_DANG;
            text = TelegramAdapterMessages.CHI_DUNG_MOT_LAN_TRONG.formatted(hint);
        }
        try {
            api.sendMessage(chatId, text, keyboard(message));
        } catch (TelegramApiException e) {
            throw translate(e);
        }
    }

    @Override
    public Optional<byte[]> downloadPhoto(String photoRef) {
        try {
            return Optional.of(api.downloadFile(photoRef));
        } catch (TelegramApiException e) {
            log.warn("Không tải được ảnh từ Telegram: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void sendPhoto(String chatId, String photoRef, byte[] backup, String caption) {
        sendPhoto(chatId, photoRef, backup, OutgoingMessage.of(caption));
    }

    @Override
    public void sendPhoto(String chatId, String photoRef, byte[] backup, OutgoingMessage message) {
        try {
            if (photoRef != null) {
                api.sendPhoto(chatId, photoRef, message.text(), keyboard(message));
                return;
            }
        } catch (TelegramApiException e) {
            if (backup == null) {
                throw translate(e);
            }
            log.info("Gửi ảnh bằng file_id lỗi ({}), tải lên từ bản sao lưu", e.getMessage());
        }
        if (backup == null) {
            throw new ChannelException(ChannelException.Kind.PERMANENT, TelegramAdapterMessages.KHONG_CO_ANH_DE_GUI);
        }
        try {
            api.uploadPhoto(chatId, backup, message.text(), keyboard(message));
        } catch (TelegramApiException e) {
            throw translate(e);
        }
    }

    @Override
    public boolean reachable() {
        try {
            return api.getMe() != null;
        } catch (TelegramApiException e) {
            log.warn("Telegram không trả lời: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void sendVoice(String chatId, byte[] ogg) {
        api.uploadVoice(chatId, ogg);
    }

    @Override
    public void acknowledgeTap(IncomingMessage cb) {
        try {
            api.answerCallbackQuery(cb.callbackId(), null);
        } catch (TelegramApiException e) {
            log.debug("answerCallbackQuery lỗi: {}", e.getMessage());
        }
    }

    @Override
    public void acknowledge(IncomingMessage cb, String toast, String appendText) {
        try {
            api.answerCallbackQuery(cb.callbackId(), toast);
        } catch (TelegramApiException e) {
            log.debug("answerCallbackQuery lỗi: {}", e.getMessage());
        }
        if (cb.messageId() == null) {
            return;
        }
        try {
            if (appendText != null && cb.messageText() != null) {
                api.editMessageText(cb.externalChatId(), cb.messageId(), cb.messageText() + "\n\n" + appendText);
            } else {
                api.removeKeyboard(cb.externalChatId(), cb.messageId());
            }
        } catch (TelegramApiException e) {
            // Tin quá cũ (> 48h) hoặc nội dung không đổi → bỏ qua
            log.debug("Sửa tin sau khi bấm nút lỗi: {}", e.getMessage());
        }
    }

    @Override
    public void refresh(IncomingMessage cb, OutgoingMessage message) {
        acknowledgeTap(cb);
        if (cb.messageId() == null) {
            send(cb.externalChatId(), message);
            return;
        }
        try {
            api.editMessage(cb.externalChatId(), cb.messageId(), message.text(), keyboard(message));
        } catch (TelegramApiException e) {
            // Nội dung không đổi hoặc tin quá cũ: không cần báo người dùng
            log.debug("Cập nhật tin lỗi: {}", e.getMessage());
        }
    }

    private static boolean localLink(String link) {
        String host = URI.create(link).getHost();
        return !"https".equalsIgnoreCase(URI.create(link).getScheme())
                || "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
    }

    public static Map<String, Object> keyboard(OutgoingMessage m) {
        String link = m.dashboardLink();
        if (link != null) {
            Map<String, Object> button = localLink(link)
                    ? Map.of("text", TelegramAdapterMessages.SAO_CHEP_LIEN_KET, "copy_text", Map.of("text", link))
                    : Map.of("text", TelegramAdapterMessages.MO_DASHBOARD, "url", link);
            return Map.of("inline_keyboard", List.of(List.of(button)));
        }
        if (m.buttons().isEmpty()) {
            return null;
        }
        // Menu chính: bàn phím ghim dưới ô nhập, mở đoạn chat là thấy. Bấm nút sẽ gửi đúng chữ trên nút.
        if (m.buttons().stream().flatMap(List::stream).allMatch(b -> b.data().startsWith("menu:"))) {
            var keys = m.buttons().stream()
                    .map(row -> row.stream().map(b -> Map.of("text", b.label())).toList())
                    .toList();
            return Map.of("keyboard", keys, "resize_keyboard", true, "is_persistent", true);
        }
        List<List<Map<String, String>>> rows = m.buttons().stream()
                .map(row -> row.stream().map(b -> Map.of("text", b.label(), "callback_data", b.data())).toList())
                .toList();
        return Map.of("inline_keyboard", rows);
    }

    public static ChannelException translate(TelegramApiException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
        if (e.isNetwork() || e.errorCode() == HttpCodes.TOO_MANY_REQUESTS || e.errorCode() >= HttpCodes.INTERNAL_SERVER_ERROR) {
            return new ChannelException(ChannelException.Kind.TEMPORARY, e.getMessage(), e);
        }
        if (e.errorCode() == HttpCodes.FORBIDDEN || msg.contains("chat not found") || msg.contains("user is deactivated")) {
            return new ChannelException(ChannelException.Kind.BLOCKED, e.getMessage(), e);
        }
        return new ChannelException(ChannelException.Kind.PERMANENT, e.getMessage(), e);
    }
}
