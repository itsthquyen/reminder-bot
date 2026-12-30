package vn.botnhacviec.autopilot.service.impl;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import vn.botnhacviec.autopilot.constants.AutopilotConstants;
import vn.botnhacviec.autopilot.constants.AutopilotMessages;
import vn.botnhacviec.autopilot.repository.NoticeCountRepository;
import vn.botnhacviec.autopilot.service.NoticeFatigueService;
import vn.botnhacviec.autopilot.utils.AutopilotView;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.FeatureUsed;
import vn.botnhacviec.feature.dto.NoticeSent;
import vn.botnhacviec.feature.service.UserNotificationService;

import java.util.List;
import java.util.Map;

@Service
public class NoticeFatigueServiceImpl implements NoticeFatigueService {

    private static final Map<FeatureKind, List<NoticeTopic>> TOPICS = Map.of(FeatureKind.NEWS_WATCH, List.of(NoticeTopic.NEWS),
            FeatureKind.MONEY_REPORT, List.of(NoticeTopic.WEEKLY, NoticeTopic.MONTHLY));

    private final NoticeCountRepository counts;
    private final UserNotificationService notifications;

    public NoticeFatigueServiceImpl(NoticeCountRepository counts, UserNotificationService notifications) {
        this.counts = counts;
        this.notifications = notifications;
    }

    @Override
    @EventListener
    public void sent(NoticeSent notice) {
        if (!AutopilotMessages.TIMES.containsKey(notice.topic())) return;
        int times = counts.count(notice.userId(), notice.topic(), notice.day());
        if (times >= AutopilotConstants.ASK_AFTER && counts.claimAsk(notice.userId(), notice.topic()))
            notifications.send(notice.userId(), AutopilotView.stillWant(notice.topic()));
    }

    @Override
    @EventListener
    public void used(FeatureUsed use) {
        TOPICS.getOrDefault(use.kind(), List.of()).forEach(topic -> counts.reset(use.userId(), topic));
    }
}
