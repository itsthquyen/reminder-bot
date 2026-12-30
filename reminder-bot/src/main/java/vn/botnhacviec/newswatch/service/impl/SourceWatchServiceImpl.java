package vn.botnhacviec.newswatch.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsSource.Tier;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.dto.SourceState;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.service.SourceWatchService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.guard.service.AccountGuardService;

import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SourceWatchServiceImpl implements SourceWatchService {

    /** Báo ra bài mỗi ngày nên im vài ngày đã là lạ. */
    private static final Set<Tier> PAPERS = Set.of(Tier.LOCAL, Tier.PRESS, Tier.PAID);

    private final NewsRepository news;
    private final NewsReaderRepository readers;
    private final AccountGuardService guard;
    private final UserNotificationService notifications;
    private final TimeProvider time;

    public SourceWatchServiceImpl(NewsRepository news, NewsReaderRepository readers, AccountGuardService guard,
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
            boolean broken = s.failures() > 0 && Math.max(s.okAt(), s.freshAt()) < now - NewsWatchConstants.BROKEN_AFTER.toSeconds();
            NewsSource source = NewsSource.valueOf(s.source());
            Duration quiet = PAPERS.contains(source.tier()) ? NewsWatchConstants.SILENT_PRESS_AFTER : NewsWatchConstants.SILENT_AFTER;
            boolean silent = source.tier() != Tier.STATUS && s.failures() == 0 && s.freshAt() < now - quiet.toSeconds();
            if (!broken && !silent) continue;
            var owners = readers.findEnabled().stream().map(Reader::userId).distinct().filter(guard::admin).toList();
            if (owners.isEmpty()) return;
            news.saveState(new SourceState(s.source(), s.etag(), s.lastModified(), s.nextAt(), s.failures(), s.okAt(), s.freshAt(), true));
            String text = broken ? NewsWatchMessages.BROKEN.formatted(source.topic().shown(), source.shown())
                    : NewsWatchMessages.SILENT.formatted(source.topic().shown(), source.shown(), quiet.toDays());
            owners.forEach(id -> notifications.send(id, OutgoingMessage.of(text)));
        }
    }

    @Override
    public Set<NewsSource> broken() {
        return news.findStates().values().stream().filter(s -> s.failures() > 1).map(s -> NewsSource.valueOf(s.source())).collect(Collectors.toSet());
    }
}
