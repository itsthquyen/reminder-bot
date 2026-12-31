package vn.botnhacviec.newswatch.service.impl;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import vn.botnhacviec.briefing.service.MorningPart;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.newswatch.service.NewsDigestService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.util.Optional;

/** Bản gom sáng nằm luôn trong tin buổi sáng, để 7 giờ không có hai tin cùng nói chuyện tin nóng. */
@Service
public class MorningNewsImpl implements MorningPart {

    private final NewsDigestService digests;
    private final AutoNotice notice;

    public MorningNewsImpl(NewsDigestService digests, @Qualifier("newsNoticeImpl") AutoNotice notice) {
        this.digests = digests;
        this.notice = notice;
    }

    @Override
    public boolean replacesNews(long userId) {
        return notice.available() && notice.on(userId);
    }

    @Override
    public Optional<Held> hold(AppUser user, Instant now) {
        return replacesNews(user.getId()) ? digests.holdMorning(user, now) : Optional.empty();
    }
}
