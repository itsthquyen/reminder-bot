package vn.botnhacviec.note.utils;

public final class ImageTypeDetector {

    /** Đoán định dạng ảnh từ vài byte đầu. */
    public static String mediaType(byte[] b) {
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        if (b.length >= 3 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F') {
            return "image/gif";
        }
        return b.length >= 2 && (b[0] & 255) == 0xff && (b[1] & 255) == 0xd8 ? "image/jpeg" : null;
    }

    private ImageTypeDetector() {
    }
}
