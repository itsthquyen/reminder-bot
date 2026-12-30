package vn.botnhacviec.reminder.repository;

import vn.botnhacviec.reminder.dto.ReminderCare;

import java.util.Map;
import java.util.Optional;

/** Bảng reminder_care và snooze_use. */
public interface ReminderCareRepository {

    Optional<ReminderCare> find(long reminderId);

    void save(ReminderCare care);

    void addSnooze(long userId, String choice);

    Map<String, Integer> findSnoozes(long userId);
}
