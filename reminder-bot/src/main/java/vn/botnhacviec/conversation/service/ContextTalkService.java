package vn.botnhacviec.conversation.service;

import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.List;
import java.util.Optional;

/** Hiểu câu nói tiếp nhờ nhớ đang nói về chuyện gì. */
public interface ContextTalkService {

    /** Hoàn cảnh hiện tại của tài khoản, ví dụ “last=R”, “topic=A”. Rỗng nếu chưa nói gì hoặc đã lâu. */
    List<String> state(long account);

    /** Câu gọn thay cho câu dài dòng khi rất chắc; không chắc thì trả nguyên câu. */
    String plain(long account, String text);

    /** Như {@link #plain} nhưng chỉ cho lời sửa số tiền lẫn trong câu dài: để lọt thì phần thu chi ghi thành khoản mới. */
    String correction(long account, String text);

    /** Có câu gọn cho câu này. */
    boolean knows(long account, String text);

    /** Khá chắc: hỏi lại bằng nút. */
    Optional<FeatureResult> suggest(long account, String text);

    /** Lời dời lịch đang nói tới, dù câu dài làm phần lõi định đặt lịch mới tên {@code content}. */
    boolean moves(long account, String text, String content);

    /** Có vẻ là lời sửa khoản vừa ghi: hỏi trước, để phần thu chi không ghi thành khoản mới. */
    Optional<FeatureResult> correctionToConfirm(long account, String text);

    /** Câu chỉ là than thở, cảm ơn, không nhờ làm gì nên không được lưu. */
    boolean idle(long account, String text);
}
