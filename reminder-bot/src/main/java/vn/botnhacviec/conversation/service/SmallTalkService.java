package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import java.time.LocalDateTime;

/** Tính nhanh, hỏi ngày giờ, chào hỏi và điều vừa kể về mình. */
public interface SmallTalkService {

    /** Trả lời câu hỏi ngày giờ, null nếu không phải. */
    String clockQuestion(String f, LocalDateTime now, AppUser user);

    /** Chỉ hỏi tới khi không bộ nào nhận câu này. */
    PhraseStep late(UserContext ctx, String raw);
}
