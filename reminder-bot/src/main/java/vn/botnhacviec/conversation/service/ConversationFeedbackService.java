package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.constants.FeedbackReason;

import java.time.LocalDate;

/** Aggregate reasons only. No message content, amount, prompt or display name. */
public interface ConversationFeedbackService {



    void record(long uid,LocalDate date,FeedbackReason reason);

    String describe(long uid,LocalDate date);
}
