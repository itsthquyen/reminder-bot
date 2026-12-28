package vn.botnhacviec.conversation.service;

import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Câu mà quy tắc không hiểu: hỏi bộ đoán ý đã học, rồi mới tới AI nếu người dùng bật. */
public interface LearnedPhraseService {

    /** Câu lệnh chuẩn để chạy, hoặc câu hỏi lại kèm lựa chọn. Rỗng thì trả lời “chưa hiểu” như thường. */
    Optional<FeatureResult> lastTry(UserContext context, String text);

    /** Câu không hỏi, không có ngày giờ: có thể đang tìm ghi chú, nên tìm trước khi đoán. */
    boolean hasNoTime(UserContext context, String text);

    /** Phần thu chi định trả lời {@code reply}, nhưng câu trả lời đó lửng lơ hoặc lạc đề nên nên hỏi bộ đoán trước. */
    boolean betterThan(UserContext context, String reply, String text);

    /** Quy tắc định đọc lịch, nhưng câu này gần như chắc chắn muốn sửa hay hủy lịch. */
    boolean doubtsAgenda(String text);

    /** Quy tắc định lưu thành ghi chú, nhưng câu này gần như chắc chắn là việc khác. */
    boolean doubtsNote(UserContext context, String text);

    /** Có giờ mà không nêu việc gì: “tới 16h chủ nhật hãy nhắc”. */
    boolean namesNoTask(UserContext context, String text);

    /** Quy tắc định đặt nhắc, nhưng câu này gần như chắc chắn là việc khác. */
    boolean doubtsReminder(String text);
}
