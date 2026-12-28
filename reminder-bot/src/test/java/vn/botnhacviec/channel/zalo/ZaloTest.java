package vn.botnhacviec.channel.zalo;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.channel.zalo.constants.ZaloConstants;
import vn.botnhacviec.channel.zalo.domain.PlatformToken;
import vn.botnhacviec.channel.zalo.repository.PlatformTokenRepository;
import vn.botnhacviec.channel.zalo.rest.ZaloOAuthController;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;
import vn.botnhacviec.channel.zalo.service.impl.ZaloTokenServiceImpl;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ZaloTest {

    // ------------------------------------------------------------------ chữ ký webhook

    @Test
    void verifiesWebhookSignature() {
        String body = "{\"app_id\":\"123\",\"event_name\":\"user_send_text\",\"timestamp\":\"1700000000000\"}";
        String mac = ZaloWebhook.sha256Hex("123" + body + "1700000000000" + "oa-secret");
        assertThat(ZaloWebhook.verify("mac=" + mac, "123", body, "1700000000000", "oa-secret")).isTrue();
        assertThat(ZaloWebhook.verify(mac.toUpperCase(), "123", body, "1700000000000", "oa-secret")).isTrue();
        assertThat(ZaloWebhook.verify("mac=" + mac, "123", body + " ", "1700000000000", "oa-secret")).isFalse();
        assertThat(ZaloWebhook.verify("mac=" + mac, "123", body, "1700000000000", "sai")).isFalse();
        assertThat(ZaloWebhook.verify(null, "123", body, "1700000000000", "oa-secret")).isFalse();
    }

    @Test
    void mapsWebhookEvents() {
        IncomingMessage text = ZaloWebhook.toIncoming(new ZaloWebhook.Event("123", "user_send_text", "1",
                new ZaloWebhook.Party("u1"), null, new ZaloWebhook.ZMessage("mai 8h nộp bài", "m1"))).orElseThrow();
        assertThat(text.channel()).isEqualTo(Channel.ZALO);
        assertThat(text.externalUserId()).isEqualTo("u1");
        assertThat(text.privateChat()).isTrue();
        assertThat(text.text()).isEqualTo("mai 8h nộp bài");

        IncomingMessage follow = ZaloWebhook.toIncoming(new ZaloWebhook.Event("123", "follow", "1",
                null, new ZaloWebhook.Party("u2"), null)).orElseThrow();
        assertThat(follow.event()).isEqualTo(IncomingMessage.Event.FOLLOW);

        assertThat(ZaloWebhook.toIncoming(new ZaloWebhook.Event("123", "user_send_sticker", "1",
                new ZaloWebhook.Party("u1"), null, null))).isEmpty();
    }

    @Test
    void mapsImageEventWithCaption() {
        var attachment = new ZaloWebhook.Attachment("image", new ZaloWebhook.AttachmentPayload(
                "http://f6.photo.talk.zdn.vn/9c2db3ccc0a223fc7ab3.jpg", "http://t.f6.photo.talk.zdn.vn/9c2db3ccc0a223fc7ab3.jpg"));
        IncomingMessage image = ZaloWebhook.toIncoming(new ZaloWebhook.Event("123", "user_send_image", "1",
                new ZaloWebhook.Party("u1"), null,
                new ZaloWebhook.ZMessage("/ocr chi", "m9", java.util.List.of(attachment)))).orElseThrow();
        assertThat(image.hasPhoto()).isTrue();
        assertThat(image.photoRef()).isEqualTo("http://f6.photo.talk.zdn.vn/9c2db3ccc0a223fc7ab3.jpg");
        assertThat(image.text()).isEqualTo("/ocr chi");
        assertThat(image.externalUserId()).isEqualTo("u1");

        // Thiếu ảnh hợp lệ thì bỏ qua, không tạo tin rỗng
        assertThat(ZaloWebhook.toIncoming(new ZaloWebhook.Event("123", "user_send_image", "1",
                new ZaloWebhook.Party("u1"), null, new ZaloWebhook.ZMessage(null, "m9")))).isEmpty();
        assertThat(ZaloWebhook.toIncoming(new ZaloWebhook.Event("123", "user_send_image", "1",
                new ZaloWebhook.Party("u1"), null, new ZaloWebhook.ZMessage(null, "m9",
                java.util.List.of(new ZaloWebhook.Attachment("gif", new ZaloWebhook.AttachmentPayload("http://x.zdn.vn/a", null))))))).isEmpty();
    }

    @Test
    void parsesImageEventJsonFromDocs() throws Exception {
        String body = "{\"app_id\":\"1\",\"event_name\":\"user_send_image\",\"timestamp\":\"1\",\"sender\":{\"id\":\"u1\"},"
                + "\"message\":{\"msg_id\":\"m1\",\"text\":\"\",\"attachments\":[{\"payload\":{\"thumbnail\":\"http://t.zdn.vn/a.jpg\","
                + "\"url\":\"http://f6.photo.talk.zdn.vn/a.jpg\"},\"type\":\"image\"}],\"extra\":1}}";
        var event = new com.fasterxml.jackson.databind.ObjectMapper().readValue(body, ZaloWebhook.Event.class);
        assertThat(ZaloWebhook.toIncoming(event).orElseThrow().photoRef()).isEqualTo("http://f6.photo.talk.zdn.vn/a.jpg");
    }

    @Test
    void downloadsOnlyFromZaloImageHosts() {
        assertThat(ZaloApiClient.trustedImageUrl("https://f6.photo.talk.zdn.vn/a.jpg")).isTrue();
        assertThat(ZaloApiClient.trustedImageUrl("http://f6.photo.talk.zdn.vn/a.jpg")).isTrue();
        assertThat(ZaloApiClient.trustedImageUrl("https://zdn.vn.evil.com/a.jpg")).isFalse();
        assertThat(ZaloApiClient.trustedImageUrl("https://evilzdn.vn/a.jpg")).isFalse();
        assertThat(ZaloApiClient.trustedImageUrl("https://zdn.vn@evil.com/a.jpg")).isFalse();
        assertThat(ZaloApiClient.trustedImageUrl("http://127.0.0.1/a.jpg")).isFalse();
        assertThat(ZaloApiClient.trustedImageUrl("file:///etc/passwd")).isFalse();
        assertThat(ZaloApiClient.trustedImageUrl("không phải địa chỉ")).isFalse();
        assertThat(api().client().downloadImage("http://127.0.0.1/a.jpg")).isNull();
    }

    @Test
    void downloadImageReturnsBytesAndRejectsOversize() {
        Api a = api(), b = api(), c = api();
        byte[] jpg = {1, 2, 3, 4};
        a.server().expect(requestTo("https://f6.photo.talk.zdn.vn/a.jpg"))
                .andRespond(withSuccess(jpg, MediaType.IMAGE_JPEG));
        assertThat(a.client().downloadImage("https://f6.photo.talk.zdn.vn/a.jpg")).isEqualTo(jpg);

        b.server().expect(requestTo("https://f6.photo.talk.zdn.vn/big.jpg"))
                .andRespond(withSuccess(new byte[ZaloApiClient.MAX_IMAGE + 1], MediaType.IMAGE_JPEG));
        assertThat(b.client().downloadImage("https://f6.photo.talk.zdn.vn/big.jpg")).isNull();

        c.server().expect(requestTo("https://f6.photo.talk.zdn.vn/gone.jpg"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withStatus(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        assertThat(c.client().downloadImage("https://f6.photo.talk.zdn.vn/gone.jpg")).isNull();
    }

    @Test
    void pkceChallengeMatchesRfc7636Example() {
        assertThat(ZaloOAuthController.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
                .isEqualTo("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM");
    }

    // ------------------------------------------------------------------ gọi API

    private record Api(ZaloApiClient client, MockRestServiceServer server) {
    }

    private static Api api() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        return new Api(new ZaloApiClient(builder, "https://openapi.zalo.me", "https://oauth.zaloapp.com",
                "app1", "secret1", true), server);
    }

    @Test
    void sendsTextWithAccessTokenHeader() {
        Api a = api();
        a.server().expect(requestTo("https://openapi.zalo.me/v3.0/oa/message/cs"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("access_token", "tok"))
                .andExpect(content().json("{\"recipient\":{\"user_id\":\"u1\"},\"message\":{\"text\":\"xin chào\"}}"))
                .andRespond(withSuccess("{\"error\":0,\"message\":\"Success\"}", MediaType.APPLICATION_JSON));
        a.client().sendText("tok", "u1", "xin chào");
        a.server().verify();
    }

    @Test
    void sendErrorBecomesException() {
        Api a = api();
        a.server().expect(requestTo("https://openapi.zalo.me/v3.0/oa/message/cs"))
                .andRespond(withSuccess("{\"error\":-216,\"message\":\"Access token is invalid\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> a.client().sendText("tok", "u1", "x"))
                .isInstanceOf(ZaloApiException.class).hasMessageContaining("-216");
    }

    @Test
    void parsesTokenResponseWithStringExpiry() {
        Api a = api();
        a.server().expect(requestTo("https://oauth.zaloapp.com/v4/oa/access_token"))
                .andExpect(header("secret_key", "secret1"))
                .andExpect(content().formDataContains(java.util.Map.of("grant_type", "refresh_token",
                        "refresh_token", "r1", "app_id", "app1")))
                .andRespond(withSuccess("{\"access_token\":\"a2\",\"refresh_token\":\"r2\",\"expires_in\":\"90000\"}",
                        MediaType.APPLICATION_JSON));
        ZaloApiClient.TokenResponse r = a.client().refresh("r1");
        assertThat(r.accessToken()).isEqualTo("a2");
        assertThat(r.refreshToken()).isEqualTo("r2");
        assertThat(r.expiresInSeconds()).isEqualTo(90000);
    }

    // ------------------------------------------------------------------ token

    /** TransactionTemplate chạy thẳng callback (không cần DB thật). */
    static class DirectTx extends TransactionTemplate {
        @Override
        public <T> T execute(TransactionCallback<T> action) {
            return action.doInTransaction(Mockito.mock(TransactionStatus.class));
        }
    }

    @Test
    void refreshesOnlyWhenNearExpiryAndKeepsNewRefreshToken() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-15T00:00:00Z"));
        PlatformTokenRepository repo = Mockito.mock(PlatformTokenRepository.class);
        ZaloApiClient client = Mockito.mock(ZaloApiClient.class);
        PlatformToken token = new PlatformToken(ZaloConstants.NAME);
        token.update("a1", "r1", clock.instant().plus(Duration.ofHours(10)), clock.instant());
        Mockito.when(repo.lockByName(ZaloConstants.NAME)).thenReturn(Optional.of(token));
        Mockito.when(repo.findById(ZaloConstants.NAME)).thenReturn(Optional.of(token));
        Mockito.when(client.refresh("r1")).thenReturn(new ZaloApiClient.TokenResponse("a2", "r2", 90000));
        ZaloTokenService svc = new ZaloTokenServiceImpl(repo, client, new TimeProvider(clock), new DirectTx());

        assertThat(svc.refreshIfNeeded()).isFalse(); // còn 10 giờ
        assertThat(svc.accessToken()).isEqualTo("a1");

        clock.advance(Duration.ofHours(9).plusMinutes(30)); // còn 30 phút
        assertThat(svc.refreshIfNeeded()).isTrue();
        assertThat(token.getAccessToken()).isEqualTo("a2");
        assertThat(token.getRefreshToken()).isEqualTo("r2");
    }

    @Test
    void canSendOnlyInsideInteractionWindow() {
        ZaloAdapter adapter = new ZaloAdapter(Mockito.mock(ZaloApiClient.class), Mockito.mock(ZaloTokenService.class),
                Duration.ofDays(7));
        Instant now = Instant.parse("2026-12-15T00:00:00Z");
        ChannelAccount acc = new ChannelAccount(1L, Channel.ZALO, "u1", "u1", true, now);
        assertThat(adapter.canSendNow(acc, now)).isFalse(); // chưa từng nhắn
        acc.touchInbound("u1", now.minus(Duration.ofDays(6)));
        assertThat(adapter.canSendNow(acc, now)).isTrue();
        assertThat(adapter.canSendNow(acc, now.plus(Duration.ofDays(2)))).isFalse();
        assertThat(adapter.supportsButtons()).isFalse();
    }
}
