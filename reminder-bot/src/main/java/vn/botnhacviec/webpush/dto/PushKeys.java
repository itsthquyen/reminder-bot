package vn.botnhacviec.webpush.dto;

/** Cặp khóa của bot, dạng base64url: khóa công khai 65 byte, khóa riêng 32 byte. */
public record PushKeys(String publicKey, String privateKey) {
}
