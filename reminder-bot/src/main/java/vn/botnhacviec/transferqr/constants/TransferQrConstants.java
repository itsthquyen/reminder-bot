package vn.botnhacviec.transferqr.constants;

/** Các mã theo chuẩn EMVCo và VietQR của NAPAS. */
public final class TransferQrConstants {

    public static final String NAPAS_AID = "A000000727";
    /** Chuyển nhanh tới số tài khoản. */
    public static final String TO_ACCOUNT = "QRIBFTTA";
    public static final String CURRENCY_VND = "704";
    public static final String COUNTRY = "VN";
    public static final int MAX_NOTE = 25;
    public static final int IMAGE_SIZE = 600;
    public static final int CRC_START = 0xFFFF;
    public static final int CRC_POLYNOMIAL = 0x1021;
    public static final int MAX_PEOPLE = 50;

    // bước ngữ cảnh
    public static final String PROFILE_STEP = "PROFILE";
    public static final String REPLACE_STEP = "REPLACE";
    public static final String REMOVE_STEP = "REMOVE";
    public static final String QR_STEP = "QR";
    public static final String RECEIVED_STEP = "RECEIVED";

    private TransferQrConstants() {
    }
}
