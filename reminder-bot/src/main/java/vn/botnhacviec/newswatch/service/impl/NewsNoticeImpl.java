package vn.botnhacviec.newswatch.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;

import java.util.Set;

/** Tin nóng trong bảng bật tắt: bật là mọi chủ đề, tắt là tắt hết. Chỉnh riêng từng chủ đề thì nói bằng lời. */
@Service
public class NewsNoticeImpl implements AutoNotice {

    private final NewsReaderRepository readers;
    private final TimeProvider time;
    private final boolean available;

    public NewsNoticeImpl(NewsReaderRepository readers, TimeProvider time, @Value("${app.news-watch.enabled:true}") boolean enabled,
            @Value("${app.features.disabled:}") Set<String> disabled) {
        this.readers = readers;
        this.time = time;
        this.available = enabled && !disabled.contains(FeatureKind.NEWS_WATCH.key());
    }

    @Override
    public NoticeTopic topic() {
        return NoticeTopic.NEWS;
    }

    @Override
    public boolean available() {
        return available;
    }

    @Override
    public boolean on(long userId) {
        return readers.find(userId).stream().anyMatch(Reader::enabled);
    }

    /** Tin có trước lúc bật chỉ nằm trong bản đầu tiên, không báo dồn từng tin. */
    @Override
    public void turn(long userId, boolean on) {
        long now = time.now().getEpochSecond();
        for (NewsTopic topic : NewsTopic.values()) {
            Reader mine = readers.find(userId).stream().filter(r -> r.topic() == topic).findFirst().orElseGet(() -> Reader.fresh(userId, topic, now));
            if (mine.enabled() != on) readers.save(mine.withEnabled(on, now));
        }
    }

    @Override
    public String when(long userId) {
        return NewsWatchMessages.NOTICE_WHEN;
    }
}
