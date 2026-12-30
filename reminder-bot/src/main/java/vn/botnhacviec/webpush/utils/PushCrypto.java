package vn.botnhacviec.webpush.utils;

import vn.botnhacviec.webpush.constants.WebPushConstants;
import vn.botnhacviec.webpush.dto.PushDevice;
import vn.botnhacviec.webpush.dto.PushKeys;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

/** Mã hóa nội dung theo RFC 8291 để chỉ trình duyệt đọc được, và ký tên bot theo RFC 8292. Chỉ dùng thư viện của Java. */
public final class PushCrypto {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String CURVE = "secp256r1";
    private static final String HMAC = "HmacSHA256";
    private static final int COORDINATE = 32;
    private static final int KEY_BYTES = 16;
    private static final int NONCE_BYTES = 12;
    /** Đánh dấu khối cuối cùng. */
    private static final byte LAST_RECORD = 2;

    private PushCrypto() {
    }

    public static PushKeys newKeys() throws GeneralSecurityException {
        KeyPair pair = pair();
        return new PushKeys(ENCODER.encodeToString(encode((ECPublicKey) pair.getPublic())),
                ENCODER.encodeToString(fixed(((ECPrivateKey) pair.getPrivate()).getS())));
    }

    private static KeyPair pair() throws GeneralSecurityException {
        var generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec(CURVE), RANDOM);
        return generator.generateKeyPair();
    }

    public static byte[] encrypt(byte[] plain, PushDevice device) throws GeneralSecurityException {
        byte[] salt = new byte[WebPushConstants.SALT_BYTES];
        RANDOM.nextBytes(salt);
        KeyPair once = pair();
        return encrypt(plain, device, salt, (ECPrivateKey) once.getPrivate(), encode((ECPublicKey) once.getPublic()));
    }

    /** Dùng trong kiểm thử với ví dụ mẫu của RFC 8291. */
    static byte[] encrypt(byte[] plain, PushDevice device, byte[] salt, ECPrivateKey ours, byte[] oursPublic) throws GeneralSecurityException {
        byte[] theirs = DECODER.decode(device.p256dh());
        var agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(ours);
        agreement.doPhase(publicKey(theirs), true);
        byte[] info = join("WebPush: info\0".getBytes(StandardCharsets.US_ASCII), theirs, oursPublic);
        byte[] secret = expand(hmac(DECODER.decode(device.auth()), agreement.generateSecret()), info, COORDINATE);
        byte[] extracted = hmac(salt, secret);
        byte[] key = expand(extracted, "Content-Encoding: aes128gcm\0".getBytes(StandardCharsets.US_ASCII), KEY_BYTES);
        byte[] nonce = expand(extracted, "Content-Encoding: nonce\0".getBytes(StandardCharsets.US_ASCII), NONCE_BYTES);
        var cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(WebPushConstants.TAG_BITS, nonce));
        byte[] body = cipher.doFinal(join(plain, new byte[]{LAST_RECORD}));
        byte[] header = ByteBuffer.allocate(Integer.BYTES + 1).putInt(WebPushConstants.RECORD_SIZE).put((byte) oursPublic.length).array();
        return join(salt, header, oursPublic, body);
    }

    /** Thẻ VAPID: dịch vụ đẩy biết tin do bot này gửi. */
    public static String token(String audience, String subject, long expires, PushKeys keys) throws GeneralSecurityException {
        String head = ENCODER.encodeToString("{\"typ\":\"JWT\",\"alg\":\"ES256\"}".getBytes(StandardCharsets.UTF_8));
        String claims = ENCODER.encodeToString("{\"aud\":\"%s\",\"exp\":%d,\"sub\":\"%s\"}"
                .formatted(audience, expires, subject).getBytes(StandardCharsets.UTF_8));
        var signature = Signature.getInstance("SHA256withECDSAinP1363Format");
        signature.initSign(privateKey(DECODER.decode(keys.privateKey())));
        signature.update((head + "." + claims).getBytes(StandardCharsets.US_ASCII));
        return head + "." + claims + "." + ENCODER.encodeToString(signature.sign());
    }

    /** Khóa trình duyệt gửi lên có đúng dạng và nằm trên đường cong không. */
    public static boolean valid(PushDevice device) {
        try {
            byte[] key = DECODER.decode(device.p256dh());
            if (key.length != WebPushConstants.PUBLIC_KEY_BYTES || DECODER.decode(device.auth()).length != WebPushConstants.AUTH_BYTES) return false;
            var agreement = KeyAgreement.getInstance("ECDH");
            agreement.init(pair().getPrivate());
            agreement.doPhase(publicKey(key), true);
            return true;
        } catch (GeneralSecurityException | IllegalArgumentException | NullPointerException e) {
            return false;
        }
    }

    static ECPrivateKey privateKey(byte[] raw) throws GeneralSecurityException {
        return (ECPrivateKey) KeyFactory.getInstance("EC").generatePrivate(new ECPrivateKeySpec(new BigInteger(1, raw), curve()));
    }

    static ECPublicKey publicKey(byte[] raw) throws GeneralSecurityException {
        var point = new ECPoint(new BigInteger(1, Arrays.copyOfRange(raw, 1, COORDINATE + 1)),
                new BigInteger(1, Arrays.copyOfRange(raw, COORDINATE + 1, raw.length)));
        return (ECPublicKey) KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(point, curve()));
    }

    private static ECParameterSpec curve() throws GeneralSecurityException {
        var parameters = AlgorithmParameters.getInstance("EC");
        parameters.init(new ECGenParameterSpec(CURVE));
        return parameters.getParameterSpec(ECParameterSpec.class);
    }

    private static byte[] encode(ECPublicKey key) {
        return join(new byte[]{4}, fixed(key.getW().getAffineX()), fixed(key.getW().getAffineY()));
    }

    /** Số nguyên thành đúng 32 byte. */
    private static byte[] fixed(BigInteger value) {
        byte[] raw = value.toByteArray(), out = new byte[COORDINATE];
        int length = Math.min(raw.length, COORDINATE);
        System.arraycopy(raw, raw.length - length, out, COORDINATE - length, length);
        return out;
    }

    private static byte[] hmac(byte[] key, byte[] data) throws GeneralSecurityException {
        var mac = Mac.getInstance(HMAC);
        mac.init(new SecretKeySpec(key, HMAC));
        return mac.doFinal(data);
    }

    /** HKDF-Expand với đầu ra không quá một khối. */
    private static byte[] expand(byte[] key, byte[] info, int length) throws GeneralSecurityException {
        return Arrays.copyOf(hmac(key, join(info, new byte[]{1})), length);
    }

    private static byte[] join(byte[]... parts) {
        var out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.writeBytes(part);
        return out.toByteArray();
    }
}
