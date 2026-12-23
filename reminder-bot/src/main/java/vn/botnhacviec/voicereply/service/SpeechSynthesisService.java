package vn.botnhacviec.voicereply.service;

import java.util.Optional;

/** Đọc chữ thành tiếng ngay trên máy chủ, không gửi chữ ra ngoài. */
public interface SpeechSynthesisService {

    /** Đã bật và đã cài giọng đọc chưa. */
    boolean ready();

    /** Tệp OGG; rỗng nếu chưa sẵn sàng, đang bận hoặc đọc lỗi. speed và volume là phần trăm. */
    Optional<byte[]> speak(String text, int speed, int volume);
}
