package vn.botnhacviec.language.dto;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Kết quả đọc một câu tiếng Việt.
 *
 * @param eventAt       thời điểm của việc (giờ địa phương người dùng); null nếu lỗi
 * @param recurrence    quy tắc lặp; null nếu nhắc một lần
 * @param remindBefore  nhắc trước bao lâu; null nếu nhắc đúng giờ
 * @param content       nội dung việc (đã bỏ phần thời gian và từ thừa); có thể rỗng
 * @param timeDefaulted true nếu người dùng không nói giờ cụ thể và parser tự chọn giờ mặc định
 * @param error         null nếu đọc thành công
 */
public record ParseResult(
        LocalDateTime eventAt,
        Recurrence recurrence,
        Duration remindBefore,
        String content,
        boolean timeDefaulted,
        Error error
) {

    public enum Error {
        /** Không tìm thấy thông tin thời gian nào. */
        NO_TIME,
        /** Thời điểm đã qua. */
        PAST,
        INVALID
    }

    public boolean ok() {
        return error == null;
    }

    public static ParseResult fail(Error error, String content) {
        return new ParseResult(null, null, null, content, false, error);
    }
}
