package vn.botnhacviec.channel.zalobot;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.zalobot.constants.ZaloBotConstants;

import java.util.Optional;

/** Một sự kiện Zalo gửi tới webhook. Hiện chỉ nhận tin chữ trong chat riêng; nhóm còn đang thử nghiệm phía Zalo. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ZaloBotUpdate(@JsonProperty("event_name") String event, Message message) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(@JsonProperty("message_id") String id, Sender from, Chat chat, String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sender(String id, @JsonProperty("display_name") String name, @JsonProperty("is_bot") boolean bot) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Chat(String id, @JsonProperty("chat_type") String type) {
    }

    public Optional<IncomingMessage> incoming() {
        if (!ZaloBotConstants.TEXT_EVENT.equals(event) || message == null || message.text() == null || message.from() == null
                || message.from().bot() || message.from().id() == null || message.chat() == null || message.chat().id() == null
                || !ZaloBotConstants.PRIVATE_CHAT.equals(message.chat().type())) return Optional.empty();
        return Optional.of(IncomingMessage.text(Channel.ZALO_BOT, message.from().id(), message.chat().id(), true, message.from().name(), message.text())
                .withSourceId(message.id()));
    }
}
