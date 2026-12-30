package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.insight.constants.MoneyHabitConstants;
import vn.botnhacviec.insight.constants.NoticeMessages;
import vn.botnhacviec.insight.dto.MoneyHabit;
import vn.botnhacviec.insight.repository.MoneyHabitRepository;

import java.time.LocalTime;

/** Nhắc khi cả ngày chưa ghi khoản nào, trong bảng bật tắt. */
@Service
public class EveningNoticeImpl implements AutoNotice {

    private final MoneyHabitRepository habits;

    public EveningNoticeImpl(MoneyHabitRepository habits) {
        this.habits = habits;
    }

    private LocalTime at(long userId) {
        return habits.find(userId).map(MoneyHabit::at).orElse(MoneyHabitConstants.EVENING_AT);
    }

    @Override
    public NoticeTopic topic() {
        return NoticeTopic.EVENING;
    }

    @Override
    public boolean on(long userId) {
        return habits.find(userId).filter(MoneyHabit::on).isPresent();
    }

    @Override
    public void turn(long userId, boolean on) {
        if (on(userId) != on) habits.save(userId, on, at(userId));
    }

    @Override
    public String when(long userId) {
        return NoticeMessages.EVENING.formatted(VnFormat.time(at(userId)));
    }
}
