package vn.botnhacviec.note.utils;

public final class ImageTypeDetector {

    /** Đoán định dạng ảnh từ vài byte đầu. */
    public static String mediaType(byte[] b) {
        if (has(b, 0, "\u0089PNG") && b.length >= 8) return "image/png";
        if (has(b, 0, "RIFF") && has(b, 8, "WEBP")) return "image/webp";
        if (has(b, 0, "GIF")) return "image/gif";
        return has(b, 0, "\u00ff\u00d8") ? "image/jpeg" : null;
    }

    /** Các byte từ vị trí này có đúng dấu hiệu nhận dạng không. */
    private static boolean has(byte[] b, int from, String mark) {
        if (b.length < from + mark.length()) return false;
        for (int i = 0; i < mark.length(); i++) {
            if ((b[from + i] & 0xFF) != mark.charAt(i)) return false;
        }
        return true;
    }

    private ImageTypeDetector() {
    }
}
