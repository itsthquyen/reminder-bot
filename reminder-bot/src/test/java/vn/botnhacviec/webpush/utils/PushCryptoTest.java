package vn.botnhacviec.webpush.utils;

import org.junit.jupiter.api.Test;
import vn.botnhacviec.webpush.dto.PushDevice;
import vn.botnhacviec.webpush.service.impl.WebPushServiceImpl;

import java.nio.charset.StandardCharsets;
import java.security.Signature;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class PushCryptoTest {

    private static final Base64.Decoder B64 = Base64.getUrlDecoder();
    private static final PushDevice DEVICE = new PushDevice("https://fcm.googleapis.com/x",
            "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4", "BTBZMqHH6r4Tts7J_aSIgg");

    /** Ví dụ mẫu ở mục 5 của RFC 8291. */
    @Test
    void matchesTheExampleOfTheStandard() throws Exception {
        byte[] body = PushCrypto.encrypt("When I grow up, I want to be a watermelon".getBytes(StandardCharsets.UTF_8), DEVICE,
                B64.decode("DGv6ra1nlYgDCS1FRnbzlw"), PushCrypto.privateKey(B64.decode("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw")),
                B64.decode("BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8"));
        assertThat(Base64.getUrlEncoder().withoutPadding().encodeToString(body)).isEqualTo(
                "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_"
                        + "yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN");
    }

    @Test
    void signsATokenTheServiceCanVerify() throws Exception {
        var keys = PushCrypto.newKeys();
        String token = PushCrypto.token("https://fcm.googleapis.com", "https://bot.example.com", 1_800_000_000L, keys);
        String[] parts = token.split("\\.");
        assertThat(new String(B64.decode(parts[1]), StandardCharsets.UTF_8)).contains("\"aud\":\"https://fcm.googleapis.com\"", "1800000000");
        var verifier = Signature.getInstance("SHA256withECDSAinP1363Format");
        verifier.initVerify(PushCrypto.publicKey(B64.decode(keys.publicKey())));
        verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
        assertThat(verifier.verify(B64.decode(parts[2]))).isTrue();
    }

    @Test
    void refusesBrokenKeysAndUnknownServers() {
        assertThat(PushCrypto.valid(DEVICE)).isTrue();
        assertThat(PushCrypto.valid(new PushDevice(DEVICE.endpoint(), "BAAA", DEVICE.auth()))).isFalse();
        assertThat(PushCrypto.valid(new PushDevice(DEVICE.endpoint(), "B" + "A".repeat(86), DEVICE.auth()))).as("điểm không nằm trên đường cong").isFalse();
        assertThat(PushCrypto.valid(new PushDevice(DEVICE.endpoint(), null, null))).isFalse();
        assertThat(WebPushServiceImpl.trusted("https://fcm.googleapis.com/fcm/send/abc")).isTrue();
        assertThat(WebPushServiceImpl.trusted("https://wns2-sg2p.notify.windows.com/w/?token=a")).isTrue();
        for (String bad : new String[]{"http://fcm.googleapis.com/x", "https://127.0.0.1/x", "https://fcm.googleapis.com.evil.vn/x",
                "https://a@fcm.googleapis.com/x", "https://fcm.googleapis.com:8443/x", "không phải địa chỉ"})
            assertThat(WebPushServiceImpl.trusted(bad)).as(bad).isFalse();
    }
}
