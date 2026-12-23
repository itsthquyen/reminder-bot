package vn.botnhacviec.common.constants;

/** Câu trả lời của CryptoService. Chỗ %s được điền bằng formatted(). */
public final class CryptoMessages {

    // loadKey
    public static final String NOTES_ENCRYPTION_KEY_PHAI_LA = "NOTES_ENCRYPTION_KEY phải là base64 của đúng 32 byte";
    public static final String THIEU_NOTES_ENCRYPTION_KEY_TAO = "Thiếu NOTES_ENCRYPTION_KEY. Tạo khóa: openssl rand -base64 32";
    public static final String KHONG_DOC_TAO_DUOC_FILE = "Không đọc/tạo được file khóa %s";

    // encrypt
    public static final String MA_HOA_THAT_BAI = "Mã hóa thất bại";

    // decrypt
    public static final String GIAI_MA_THAT_BAI_SAI = "Giải mã thất bại (sai khóa NOTES_ENCRYPTION_KEY?)";

    private CryptoMessages() {
    }
}
