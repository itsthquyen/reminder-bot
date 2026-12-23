package vn.botnhacviec.common.service;

/**
 * Mã hóa ghi chú và ảnh bằng AES-256-GCM. Mỗi lần mã hóa dùng IV ngẫu nhiên; kết quả = IV (12 byte) + bản mã.
 * <p>
 * Khóa lấy từ NOTES_ENCRYPTION_KEY (base64 của 32 byte). Chạy trên máy cá nhân mà chưa đặt khóa thì tự tạo
 * file {@code data/notes.key}. Trên server (profile prod) bắt buộc phải đặt khóa.
 * <b>Mất khóa = không đọc lại được ghi chú.</b>
 */
public interface CryptoService {

    byte[] encrypt(byte[] plain);

    byte[] decrypt(byte[] data);

    String encryptText(String s);

    String decryptText(String s);
}
