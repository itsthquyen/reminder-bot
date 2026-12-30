package vn.botnhacviec.ainews.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.AiNewsMessages;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.dto.Reader;
import vn.botnhacviec.ainews.dto.SourceState;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.ainews.repository.NewsReaderRepository;
import vn.botnhacviec.ainews.service.SourceWatchService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.guard.service.AccountGuardService;

import java.util.List;

@Service
public class SourceWatchServiceImpl implements SourceWatchService {

    private final AiNewsRepository news;
    private final NewsReaderRepository readers;
    private final AccountGuardService guard;
    private final UserNotificationService notifications;
    private final TimeProvider time;

    public SourceWatchServiceImpl(AiNewsRepository news, NewsReaderRepository readers, AccountGuardService guard,
            UserNotificationService notifications, TimeProvider time) {
        this.news = news;
        this.readers = readers;
        this.guard = guard;
        this.notifications = notifications;
        this.time = time;
    }

    @Override
    public void warnOwner() {
        long now = time.now().getEpochSecond();
        for (SourceState s : news.findStates().values()) {
            if (s.warned()) continue;
            boolean broken = s.failures() > 0 && Math.max(s.okAt(), s.freshAt()) < now - AiNewsConstants.BROKEN_AFTER.toSeconds();
            boolean silent = NewsSource.valueOf(s.source()).tier() != NewsSource.Tier.STATUS
                    && s.failures() == 0 && s.freshAt() < now - AiNewsConstants.SILENT_AFTER.toSeconds();
            if (!broken && !silent) continue;
            var owners = readers.findEnabled().stream().map(Reader::userId).filter(guard::admin).toList();
            if (owners.isEmpty()) return;
            news.saveState(new SourceState(s.source(), s.etag(), s.lastModified(), s.nextAt(), s.failures(), s.okAt(), s.freshAt(), true));
            String text = (broken ? AiNewsMessages.BROKEN : AiNewsMessages.SILENT).formatted(NewsSource.valueOf(s.source()).shown());
            owners.forEach(id -> notifications.send(id, OutgoingMessage.of(text)));
        }
    }

    @Override
    public List<String> broken() {
        return news.findStates().values().stream().filter(s -> s.failures() > 1).map(s -> NewsSource.valueOf(s.source()).shown()).sorted().toList();
    }
}
