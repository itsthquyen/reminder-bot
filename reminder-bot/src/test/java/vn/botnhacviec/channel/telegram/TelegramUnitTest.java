package vn.botnhacviec.channel.telegram;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.telegram.TelegramDtos.CallbackQuery;
import vn.botnhacviec.channel.telegram.TelegramDtos.Chat;
import vn.botnhacviec.channel.telegram.TelegramDtos.Message;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;
import vn.botnhacviec.channel.telegram.TelegramDtos.User;
import vn.botnhacviec.channel.telegram.rest.TelegramWebhookController;
import vn.botnhacviec.config.AppProperties;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TelegramUnitTest {
    @Test
    void imageDocumentKeepsCaptionAndOriginalFileType() {
        var json = """
            {"update_id":9,"message":{"message_id":3,"from":{"id":42,"is_bot":false,"first_name":"Minh"},
             "chat":{"id":42,"type":"private"},"caption":"ảnh chụp",
             "document":{"file_id":"abc","file_name":"screen.PNG","mime_type":"image/png"}}}
            """;
        var mapper = new tools.jackson.databind.ObjectMapper();
        for (String mime : List.of("image/png", "application/octet-stream", "application/pdf")) {
            Update update = mapper.readValue(json.replace("image/png", mime), Update.class);
            var in = TelegramUpdateHandler.toIncoming(update).orElseThrow();
            if (mime.equals("application/pdf")) {
                assertThat(in.hasPhoto()).isFalse();
            } else {
                assertThat(in.photoRef()).isEqualTo("document:abc");
                assertThat(in.text()).isEqualTo("ảnh chụp");
            }
        }
    }


    private static final User USER = new User(42, false, "Minh", "Nguyễn", "minh");

    @Test
    void mapsPrivateTextMessage() {
        Update u = new Update(1, new Message(10, USER, new Chat(42, "private", null), "mai 8h nộp bài"), null);
        IncomingMessage m = TelegramUpdateHandler.toIncoming(u).orElseThrow();
        assertThat(m.externalUserId()).isEqualTo("42");
        assertThat(m.privateChat()).isTrue();
        assertThat(m.displayName()).isEqualTo("Minh Nguyễn");
        assertThat(m.text()).isEqualTo("mai 8h nộp bài");
        assertThat(m.isCallback()).isFalse();
    }

    @Test
    void mapsCallbackAndGroupAndIgnoresBots() {
        Message old = new Message(77, null, new Chat(42, "private", null), "⏰ Đến giờ");
        IncomingMessage cb = TelegramUpdateHandler.toIncoming(
                new Update(2, null, new CallbackQuery("cbid", USER, old, "d:5"))).orElseThrow();
        assertThat(cb.callbackData()).isEqualTo("d:5");
        assertThat(cb.messageId()).isEqualTo("77");
        assertThat(cb.messageText()).isEqualTo("⏰ Đến giờ");

        IncomingMessage group = TelegramUpdateHandler.toIncoming(
                new Update(3, new Message(1, USER, new Chat(-100, "supergroup", "Nhóm"), "/list"), null)).orElseThrow();
        assertThat(group.privateChat()).isFalse();

        User bot = new User(9, true, "Bot", null, "bot");
        assertThat(TelegramUpdateHandler.toIncoming(
                new Update(4, new Message(1, bot, new Chat(9, "private", null), "hi"), null))).isEmpty();
    }

    @Test
    void mapsMentionsAndBotMembership() {
        String text = "/giao @nam và Lan làm slide";
        var entities = List.of(
                new TelegramDtos.MessageEntity("bot_command", 0, 5, null),
                new TelegramDtos.MessageEntity("mention", 6, 4, null),
                new TelegramDtos.MessageEntity("text_mention", 14, 3, new User(77, false, "Lan", null, null)));
        IncomingMessage m = TelegramUpdateHandler.toIncoming(new Update(5,
                new Message(1, USER, new Chat(-100, "group", "Nhóm"), text, entities), null)).orElseThrow();
        assertThat(m.username()).isEqualTo("minh");
        assertThat(m.chatTitle()).isEqualTo("Nhóm");
        assertThat(m.mentions()).hasSize(2);
        assertThat(m.mentions().get(0).username()).isEqualTo("nam");
        assertThat(m.mentions().get(1).externalUserId()).isEqualTo("77");

        var added = new TelegramDtos.ChatMemberUpdated(new Chat(-100, "group", "Nhóm"), USER,
                new TelegramDtos.ChatMember("left", null), new TelegramDtos.ChatMember("member", null));
        assertThat(TelegramUpdateHandler.toIncoming(new Update(6, null, null, added)).orElseThrow().event())
                .isEqualTo(IncomingMessage.Event.BOT_ADDED);
        var removed = new TelegramDtos.ChatMemberUpdated(new Chat(-100, "group", "Nhóm"), USER,
                new TelegramDtos.ChatMember("member", null), new TelegramDtos.ChatMember("kicked", null));
        assertThat(TelegramUpdateHandler.toIncoming(new Update(7, null, null, removed)).orElseThrow().event())
                .isEqualTo(IncomingMessage.Event.BOT_REMOVED);
    }

    @Test
    void mapsPhotoWithCaptionUsingLargestSize() {
        var sizes = List.of(new TelegramDtos.PhotoSize("small", "u1", 90, 90, 1000L),
                new TelegramDtos.PhotoSize("big", "u2", 1280, 960, 90000L));
        Message m = new Message(3, USER, new Chat(42, "private", null), null, null, sizes, "hóa đơn điện");
        IncomingMessage in = TelegramUpdateHandler.toIncoming(new Update(9, m, null)).orElseThrow();
        assertThat(in.hasPhoto()).isTrue();
        assertThat(in.photoRef()).isEqualTo("big");
        assertThat(in.text()).isEqualTo("hóa đơn điện");
    }

    @Test
    void loginLinkStaysInButtonIncludingFragment() {
        String link = "http://localhost:8080/app/#/login?t=test-id";
        var login = OutgoingMessage.login(link);
        var api = Mockito.mock(TelegramApiClient.class);
        new TelegramAdapter(api).send("42", login);
        verify(api).sendMessage(Mockito.eq("42"), Mockito.argThat(s -> !s.contains("test-id") && s.contains("Sao chép")),
                Mockito.eq(Map.of("inline_keyboard", List.of(List.of(Map.of("text", "📋 Sao chép liên kết",
                        "copy_text", Map.of("text", link)))))));
        String remote = "https://bot.example.com/app/#/login?t=test-id";
        assertThat(TelegramAdapter.keyboard(OutgoingMessage.login(remote))).isEqualTo(
                Map.of("inline_keyboard", List.of(List.of(Map.of("text", "🖥️ Mở dashboard", "url", remote)))));
    }

    @Test
    void buildsInlineKeyboard() {
        OutgoingMessage m = new OutgoingMessage("x", List.of(List.of(new OutgoingMessage.Button("✔️ Xong", "d:1"))));
        assertThat(TelegramAdapter.keyboard(m)).isEqualTo(
                Map.of("inline_keyboard", List.of(List.of(Map.of("text", "✔️ Xong", "callback_data", "d:1")))));
        assertThat(TelegramAdapter.keyboard(OutgoingMessage.of("x"))).isNull();
    }

    @Test
    void translatesErrors() {
        assertThat(TelegramAdapter.translate(new TelegramApiException(403, "bot was blocked by the user", null, false)).kind())
                .isEqualTo(ChannelException.Kind.BLOCKED);
        assertThat(TelegramAdapter.translate(new TelegramApiException(429, "Too Many Requests", 5, false)).kind())
                .isEqualTo(ChannelException.Kind.TEMPORARY);
        assertThat(TelegramAdapter.translate(new TelegramApiException(0, "timeout", null, true)).kind())
                .isEqualTo(ChannelException.Kind.TEMPORARY);
        assertThat(TelegramAdapter.translate(new TelegramApiException(400, "Bad Request: chat not found", null, false)).kind())
                .isEqualTo(ChannelException.Kind.BLOCKED);
        assertThat(TelegramAdapter.translate(new TelegramApiException(400, "Bad Request: message is too long", null, false)).kind())
                .isEqualTo(ChannelException.Kind.PERMANENT);
    }

    @Test
    void webhookRejectsWrongSecret() {
        TelegramUpdateHandler handler = Mockito.mock(TelegramUpdateHandler.class);
        AppProperties props = new AppProperties("https://bot.example.com", "Asia/Ho_Chi_Minh",
                new AppProperties.Scheduler(true, java.time.Duration.ofSeconds(30), 50, 3, java.time.Duration.ofMinutes(5)),
                new AppProperties.Telegram(true, "t", "b", "webhook", "secret_1234567890abc", "https://api.telegram.org"),
                new AppProperties.Zalo(false, null, null, null, "https://openapi.zalo.me", "https://oauth.zaloapp.com",
                        java.time.Duration.ofDays(7)),
                new AppProperties.Billing(false, 5, 1), null,
                new AppProperties.Ai(false, null, "claude-opus-5-5", "medium", 300),
                new AppProperties.Notes(null, "./data", false));
        try (ExecutorService ex = Executors.newVirtualThreadPerTaskExecutor()) {
            TelegramWebhookController c = new TelegramWebhookController(handler, ex, props);
            Update u = new Update(1, null, null);
            assertThat(c.receive(null, u).getStatusCode().value()).isEqualTo(403);
            assertThat(c.receive("wrong", u).getStatusCode().value()).isEqualTo(403);
            verifyNoInteractions(handler);
            assertThat(c.receive("secret_1234567890abc", u).getStatusCode().value()).isEqualTo(200);
            verify(handler, timeout(2000)).handle(u);
        }
    }
}
