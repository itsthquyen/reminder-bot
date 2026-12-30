package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.insight.constants.MonthlyReportConstants;
import vn.botnhacviec.insight.constants.NoticeMessages;
import vn.botnhacviec.insight.service.MonthlyReportService;

/** Tổng kết tháng trong bảng bật tắt. */
@Service
public class MonthlyNoticeImpl implements AutoNotice {

    private final MonthlyReportService monthly;

    public MonthlyNoticeImpl(MonthlyReportService monthly) {
        this.monthly = monthly;
    }

    @Override
    public NoticeTopic topic() {
        return NoticeTopic.MONTHLY;
    }

    @Override
    public boolean on(long userId) {
        return monthly.on(userId);
    }

    @Override
    public void turn(long userId, boolean on) {
        monthly.turn(userId, on);
    }

    @Override
    public String when(long userId) {
        return NoticeMessages.MONTHLY.formatted(VnFormat.time(MonthlyReportConstants.AT));
    }
}
