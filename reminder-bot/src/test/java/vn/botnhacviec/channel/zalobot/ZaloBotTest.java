package vn.botnhacviec.channel.zalobot;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessageHandler;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.zalobot.rest.ZaloBotWebhookController;

import java.util.concurrent.ExecutorService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class ZaloBotTest {

    /** Mẫu trong tài liệu Zalo Bot. */
    private static final String SAMPLE = """
            {"event_name":"message.text.received","message":{"message_id":"2d758cb5e222177a4e35","date":1750316131602,"message_type":"CHAT_TEXT",
            "from":{"id":"6ede9afa66b88fe6d6a9","display_name":"Ted","is_bot":false},"chat":{"id":"6ede9afa66b88fe6d6a9","chat_type":"PRIVATE"},"text":"Xin chào"}}""";
    private final ZaloBotApiClient api = mock(ZaloBotApiClient.class);
    private final ZaloBotAdapter adapter = new ZaloBotAdapter(api);

    private static ZaloBotUpdate read(String json) {
        return new ObjectMapper().readValue(json, ZaloBotUpdate.class);
    }

    @Test
    void readsTheDocumentedMessage() {
        var in = read(SAMPLE).incoming().orElseThrow();
        assertThat(in.channel()).isEqualTo(Channel.ZALO_BOT);
        assertThat(in.text()).isEqualTo("Xin chào");
        assertThat(in.externalChatId()).isEqualTo("6ede9afa66b88fe6d6a9");
        assertThat(in.messageId()).as("mã tin để không ghi hai lần").isEqualTo("2d758cb5e222177a4e35");
    }

    @Test
    void ignoresGroupsBotsAndOtherEvents() {
        assertThat(read(SAMPLE.replace("PRIVATE", "GROUP")).incoming()).isEmpty();
        assertThat(read(SAMPLE.replace("\"is_bot\":false", "\"is_bot\":true")).incoming()).isEmpty();
        assertThat(read("{\"event_name\":\"message.unsupported.received\"}").incoming()).isEmpty();
    }

    @Test
    void webhookNeedsTheSecret() {
        var executor = mock(ExecutorService.class);
        var controller = new ZaloBotWebhookController(mock(IncomingMessageHandler.class), executor, new ZaloBotProperties(true, "t", "bi-mat-123", ""));
        assertThat(controller.receive("sai", read(SAMPLE)).getStatusCode().value()).isEqualTo(403);
        assertThat(controller.receive(null, read(SAMPLE)).getStatusCode().value()).isEqualTo(403);
        verify(executor, never()).submit(any(Runnable.class));
        assertThat(controller.receive("bi-mat-123", read(SAMPLE)).getStatusCode().value()).isEqualTo(200);
        verify(executor).submit(any(Runnable.class));
    }

    @Test
    void splitsLongTextAtLineBreaks() {
        String line = "a".repeat(1500);
        adapter.send("u", OutgoingMessage.of(line + "\n" + line));
        verify(api, times(2)).sendMessage("u", line);
        Mockito.clearInvocations(api);
        adapter.send("u", OutgoingMessage.of("b".repeat(4500)));
        verify(api, times(3)).sendMessage(anyString(), argThat(t -> t.length() <= 2000));
    }

    @Test
    void refusalMovesToAnotherChannelButNetworkErrorsAreRetried() {
        assertThat(kindOf(new ZaloBotApiException(422, "x", false))).isEqualTo(ChannelException.Kind.PERMANENT);
        assertThat(kindOf(new ZaloBotApiException(410, "x", false))).isEqualTo(ChannelException.Kind.BLOCKED);
        assertThat(kindOf(new ZaloBotApiException(503, "x", false))).isEqualTo(ChannelException.Kind.TEMPORARY);
        assertThat(kindOf(new ZaloBotApiException(0, "x", true))).isEqualTo(ChannelException.Kind.TEMPORARY);
    }

    private ChannelException.Kind kindOf(ZaloBotApiException error) {
        doThrow(error).when(api).sendMessage(anyString(), anyString());
        var thrown = new ChannelException.Kind[1];
        assertThatThrownBy(() -> adapter.send("u", OutgoingMessage.of("x"))).isInstanceOfSatisfying(ChannelException.class, e -> thrown[0] = e.kind());
        return thrown[0];
    }
}
