package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.conversation.constants.ConversationFeedbackMessages;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.FeedbackReason;
import vn.botnhacviec.conversation.dto.FeedbackCount;
import vn.botnhacviec.conversation.repository.ConversationFeedbackRepository;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;

import java.time.LocalDate;
import java.util.List;

@Service
public class ConversationFeedbackServiceImpl implements ConversationFeedbackService {
    private final ConversationFeedbackRepository repository;
    public ConversationFeedbackServiceImpl(ConversationFeedbackRepository repository) {this.repository = repository;}

    @Override
    @Transactional
    public void record(long uid,LocalDate date,FeedbackReason reason) {
        repository.lockAppUserById(uid);
        int n=repository.updateConversationFeedbackOccurrencesByUserIdAndObservedOnAndReason(uid, date, reason.name());
        if(n==0) repository.insertConversationFeedback(uid, date, reason.name());
        repository.deleteConversationFeedbackByUserIdAndObservedOn(uid, date.minusDays(ConversationLimits.FEEDBACK_KEPT_DAYS));
    }

    private List<FeedbackCount> week(long uid,LocalDate date) {
        return repository.sumConversationFeedbackByUserIdAndObservedOn(uid, date.minusDays(ConversationLimits.FEEDBACK_SHOWN_DAYS), date);
    }

    @Override
    public String describe(long uid,LocalDate date) {
        var out=new StringBuilder(ConversationFeedbackMessages.NHUNG_LAN_BOT_CAN_HOI);
        var counts=week(uid,date);
        if(counts.isEmpty()) return ConversationFeedbackMessages.CHUA_CO_TRUONG_HOP_NAO.formatted(out);
        for(var count:counts) out.append("\n• ").append(count.label()).append(" · ").append(count.total());
        return ConversationFeedbackMessages.CHI_THONG_KE_SO_LAN.formatted(out);
    }
}
