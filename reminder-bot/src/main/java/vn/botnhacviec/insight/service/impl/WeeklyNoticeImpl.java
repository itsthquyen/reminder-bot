package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.constants.NoticeMessages;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.common.utils.VnFormat;

import java.time.DayOfWeek;

/** Tổng kết tuần trong bảng bật tắt. */
@Service
public class WeeklyNoticeImpl implements AutoNotice {

    private final MoneyAlertService alerts;

    public WeeklyNoticeImpl(MoneyAlertService alerts) {
        this.alerts = alerts;
    }

    @Override
    public NoticeTopic topic() {
        return NoticeTopic.WEEKLY;
    }

    @Override
    public boolean on(long userId) {
        return alerts.setting(userId).getWeeklyDay() != null;
    }

    @Override
    public void turn(long userId, boolean on) {
        if (on(userId) != on) alerts.change(userId, s -> s.setWeeklyDay(on ? InsightConstants.WEEKLY_DAY.getValue() : null));
    }

    @Override
    public String when(long userId) {
        var setting = alerts.setting(userId);
        DayOfWeek day = setting.getWeeklyDay() == null ? InsightConstants.WEEKLY_DAY : DayOfWeek.of(setting.getWeeklyDay());
        return NoticeMessages.WEEKLY.formatted(VnFormat.time(setting.getWeeklyAt()), VnFormat.dayName(day));
    }
}
