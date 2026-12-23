package vn.botnhacviec.feature.service;

import java.time.Instant;

/** Hẹn giờ gửi một tin vào nhóm. */
public interface GroupNoticeService {

    void schedule(long workspaceId, String text, Instant at);

    int sendDue();
}
