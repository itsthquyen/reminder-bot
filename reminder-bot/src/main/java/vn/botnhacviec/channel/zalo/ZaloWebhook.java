package vn.botnhacviec.channel.zalo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

/** Dữ liệu webhook của Zalo OA + kiểm tra chữ ký + chuyển thành {@link IncomingMessage}. */
public final class ZaloWebhook {

    private ZaloWebhook() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Event(
            @JsonProperty("app_id") String appId,
            @JsonProperty("event_name") String eventName,
            String timestamp,
            Party sender,
            Party follower,
            ZMessage message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Party(String id) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ZMessage(String text, @JsonProperty("msg_id") String msgId, java.util.List<Attachment> attachments) {
        public ZMessage(String text, String msgId) {
            this(text, msgId, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Attachment(String type, AttachmentPayload payload) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AttachmentPayload(String url, String thumbnail) {
    }

    /**
     * Theo tài liệu Zalo: header {@code X-ZEvent-Signature: mac=<sha256(appId + body + timestamp + OASecretKey)>}.
     */
    public static boolean verify(String header, String appId, String rawBody, String timestamp, String oaSecretKey) {
        if (header == null || oaSecretKey == null || oaSecretKey.isBlank()) {
            return false;
        }
        String given = header.strip();
        if (given.toLowerCase(Locale.ROOT).startsWith("mac=")) {
            given = given.substring(4);
        }
        String expected = sha256Hex(appId + rawBody + (timestamp == null ? "" : timestamp) + oaSecretKey);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                given.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
    }

    public static String sha256Hex(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Optional<IncomingMessage> toIncoming(Event e) {
        if (e == null || e.eventName() == null) {
            return Optional.empty();
        }
        return switch (e.eventName()) {
            case "user_send_text" -> e.sender() == null || e.message() == null ? Optional.empty()
                    : Optional.of(IncomingMessage.text(Channel.ZALO, e.sender().id(), e.sender().id(), true, null,
                    e.message().text()).withSourceId(e.message().msgId()));
            case "user_send_image" -> {
                if (e.sender() == null || e.message() == null || e.message().attachments() == null) yield Optional.empty();
                // Mỗi tin ảnh lấy ảnh đầu tiên; chú thích (nếu có) nằm ở message.text
                yield e.message().attachments().stream()
                        .filter(a -> a != null && "image".equals(a.type()) && a.payload() != null
                                && a.payload().url() != null && !a.payload().url().isBlank())
                        .findFirst()
                        .map(a -> IncomingMessage.text(Channel.ZALO, e.sender().id(), e.sender().id(), true, null,
                                e.message().text()).withPhoto(a.payload().url()).withSourceId(e.message().msgId()));
            }
            case "follow" -> {
                Party p = e.follower() != null ? e.follower() : e.sender();
                yield p == null ? Optional.empty()
                        : Optional.of(IncomingMessage.text(Channel.ZALO, p.id(), p.id(), true, null, null)
                        .withEvent(IncomingMessage.Event.FOLLOW));
            }
            default -> Optional.empty();
        };
    }
}
