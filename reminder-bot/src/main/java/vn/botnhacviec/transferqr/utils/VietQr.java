package vn.botnhacviec.transferqr.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.transferqr.constants.TransferQrConstants;

import java.nio.charset.StandardCharsets;

/** Ghép nội dung mã VietQR theo chuẩn EMVCo: từng trường gồm mã, độ dài và giá trị, cuối cùng là CRC. */
public final class VietQr {

    private VietQr() {
    }

    /** amount bằng 0 thì người chuyển tự nhập số tiền. */
    public static String payload(String bin, String account, long amount, String note) {
        String receiver = field("00", bin) + field("01", account);
        String napas = field("00", TransferQrConstants.NAPAS_AID) + field("01", receiver) + field("02", TransferQrConstants.TO_ACCOUNT);
        var out = new StringBuilder(field("00", "01")).append(field("01", amount > 0 ? "12" : "11")).append(field("38", napas))
                .append(field("53", TransferQrConstants.CURRENCY_VND));
        if (amount > 0) out.append(field("54", Long.toString(amount)));
        out.append(field("58", TransferQrConstants.COUNTRY));
        String purpose = purpose(note);
        if (!purpose.isEmpty()) out.append(field("62", field("08", purpose)));
        out.append("6304");
        return out + "%04X".formatted(crc(out.toString()));
    }

    /** Ngân hàng chỉ nhận chữ không dấu và số. */
    public static String purpose(String note) {
        String plain = ChatLanguage.fold(note == null ? "" : note).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").strip();
        return plain.length() > TransferQrConstants.MAX_NOTE ? plain.substring(0, TransferQrConstants.MAX_NOTE).strip() : plain;
    }

    private static String field(String id, String value) {
        return id + "%02d".formatted(value.length()) + value;
    }

    /** CRC-16/CCITT-FALSE. */
    public static int crc(String text) {
        int crc = TransferQrConstants.CRC_START;
        for (byte b : text.getBytes(StandardCharsets.US_ASCII)) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) crc = (crc & 0x8000) != 0 ? crc << 1 ^ TransferQrConstants.CRC_POLYNOMIAL : crc << 1;
        }
        return crc & 0xFFFF;
    }
}
