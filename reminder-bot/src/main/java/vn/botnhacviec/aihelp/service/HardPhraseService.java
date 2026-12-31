package vn.botnhacviec.aihelp.service;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Lần thử cuối cùng khi không bộ nào hiểu câu. */
public interface HardPhraseService {

    /** Đoán rồi hỏi lại; rỗng thì trả lời “chưa hiểu” như thường. */
    Optional<FeatureResult> lastTry(UserContext context, String text);

    /** Nút nhờ AI đoán câu vừa rồi, cho người chưa từng chọn có dùng AI hay không. Rỗng khi AI đang tắt hoặc câu không được gửi đi. */
    Optional<Button> offer(UserContext context, String text);
}
