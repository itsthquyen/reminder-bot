package vn.botnhacviec.reminder.service;

import vn.botnhacviec.reminder.dto.RepeatDecision;

import java.time.LocalDate;

/** Luật riêng cho lời nhắc lặp gắn với một mục trong sổ tay: sinh nhật, thói quen. Gói sổ tay cài đặt interface này. */
public interface RepeatPolicy {

    RepeatDecision repeat(long userId, long reminderId, LocalDate date);
}
