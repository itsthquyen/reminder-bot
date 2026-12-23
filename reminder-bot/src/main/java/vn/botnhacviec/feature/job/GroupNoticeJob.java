package vn.botnhacviec.feature.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.feature.service.GroupNoticeService;

/** Gửi các tin đã hẹn giờ vào nhóm. */
@Component
public class GroupNoticeJob implements FeatureJob {

    private final GroupNoticeService notices;

    public GroupNoticeJob(GroupNoticeService notices) {
        this.notices = notices;
    }

    @Override
    public void runDue() {
        notices.sendDue();
    }
}
