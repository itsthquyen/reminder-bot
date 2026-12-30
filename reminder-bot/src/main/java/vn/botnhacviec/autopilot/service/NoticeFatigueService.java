package vn.botnhacviec.autopilot.service;

import vn.botnhacviec.feature.dto.FeatureUsed;
import vn.botnhacviec.feature.dto.NoticeSent;

/** Bot tự bớt nhắn: gửi mãi mà người dùng không đụng tới thì hỏi một lần có muốn tắt không. */
public interface NoticeFatigueService {

    void sent(NoticeSent notice);

    /** Người dùng còn dùng phần này, nên đếm lại từ đầu. */
    void used(FeatureUsed use);
}
