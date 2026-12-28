package vn.botnhacviec.feedback.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.feedback.constants.ConversationFeedbackMessages;
import vn.botnhacviec.feedback.constants.FeedbackLimits;
import vn.botnhacviec.feedback.constants.FeedbackReason;
import vn.botnhacviec.feedback.dto.FeedbackCount;
import vn.botnhacviec.feedback.repository.ConversationFeedbackRepository;
import vn.botnhacviec.feedback.service.ConversationFeedbackService;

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
        repository.deleteConversationFeedbackByUserIdAndObservedOn(uid, date.minusDays(FeedbackLimits.KEPT_DAYS));
    }

    private List<FeedbackCount> week(long uid,LocalDate date) {
        return repository.sumConversationFeedbackByUserIdAndObservedOn(uid, date.minusDays(FeedbackLimits.SHOWN_DAYS), date);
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
