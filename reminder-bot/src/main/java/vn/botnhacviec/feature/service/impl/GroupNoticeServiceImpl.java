package vn.botnhacviec.feature.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.domain.GroupNotice;
import vn.botnhacviec.feature.repository.GroupNoticeRepository;
import vn.botnhacviec.feature.service.GroupNoticeService;
import vn.botnhacviec.team.service.TeamNotificationService;

import java.time.Duration;
import java.time.Instant;

@Service
@Transactional
public class GroupNoticeServiceImpl implements GroupNoticeService {

    /** Máy chủ tắt lâu quá thì không gửi bù, nhắc trễ dễ gây hiểu nhầm. */
    private static final Duration TOO_LATE = Duration.ofHours(2);

    private final GroupNoticeRepository notices;
    private final TeamNotificationService groups;
    private final TimeProvider time;

    public GroupNoticeServiceImpl(GroupNoticeRepository notices, TeamNotificationService groups, TimeProvider time) {
        this.notices = notices;
        this.groups = groups;
        this.time = time;
    }

    @Override
    public void schedule(long workspaceId, String text, Instant at) {
        notices.save(new GroupNotice(workspaceId, text, at.getEpochSecond()));
    }

    @Override
    public int sendDue() {
        Instant now = time.now();
        int sent = 0;
        for (var notice : notices.findBySentFalseAndFireAtLessThanEqual(now.getEpochSecond())) {
            notice.setSent(true);
            notices.save(notice);
            boolean fresh = Duration.ofSeconds(now.getEpochSecond() - notice.getFireAt()).compareTo(TOO_LATE) <= 0;
            if (fresh && groups.sendToGroup(notice.getWorkspaceId(), OutgoingMessage.of(notice.getText()))) sent++;
        }
        return sent;
    }
}
