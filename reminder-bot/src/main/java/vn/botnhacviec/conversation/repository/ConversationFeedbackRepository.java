package vn.botnhacviec.conversation.repository;

import vn.botnhacviec.conversation.dto.FeedbackCount;

import java.time.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của ConversationFeedbackService. */
public interface ConversationFeedbackRepository {

    Long lockAppUserById(long uid);

    int updateConversationFeedbackOccurrencesByUserIdAndObservedOnAndReason(long uid, LocalDate date, String reason);

    int insertConversationFeedback(long uid, LocalDate date, String reason);

    int deleteConversationFeedbackByUserIdAndObservedOn(long uid, LocalDate observedOn);

    List<FeedbackCount> sumConversationFeedbackByUserIdAndObservedOn(long uid, LocalDate observedOn, LocalDate date);
}
