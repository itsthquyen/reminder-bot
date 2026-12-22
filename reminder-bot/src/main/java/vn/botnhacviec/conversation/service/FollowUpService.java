package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;

/** Hiểu câu nói tắt nhờ việc vừa nói: “đổi sang 9h”, “cái kia bỏ đi”, “60k mới đúng”. */
public interface FollowUpService {

    /** Trả null nếu câu này không phải câu nói tiếp. */
    PhraseStep apply(UserContext ctx, long account, String raw, String f, LocalDateTime now, boolean question);
}
