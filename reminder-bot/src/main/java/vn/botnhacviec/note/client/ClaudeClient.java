package vn.botnhacviec.note.client;

import vn.botnhacviec.note.dto.AiTask;

import java.util.Optional;

/** Gọi AI (Claude). Tách interface để test thay bằng bản giả và để app chạy được khi chưa có AI. */
public interface ClaudeClient {

    /** AI có đang dùng được không. */
    default boolean available() {
        return true;
    }

    /**
     * Đọc ảnh: tiêu đề ngắn + chữ/số đọc được + mô tả.
     *
     * @return empty nếu AI từ chối xử lý ảnh
     */
    Optional<String> describeImage(byte[] image, String mediaType, String caption);

    /**
     * Trả lời câu hỏi dựa trên dữ liệu của người dùng.
     *
     * @param system       chỉ dẫn (ổn định → được cache)
     * @param knowledge    toàn bộ ghi chú/lịch (đặt trước câu hỏi, được cache)
     * @param conversation vài lượt hỏi đáp gần nhất (có thể rỗng)
     * @param question     câu hỏi hiện tại
     * @return empty nếu AI từ chối trả lời
     */
    Optional<String> answer(String system, String knowledge, String conversation, String question);

    /**
     * Làm một việc nhỏ. Có người đang đợi nên bỏ cuộc sau thời gian ngắn.
     *
     * @return empty nếu AI từ chối
     */
    Optional<String> ask(AiTask task);
}
