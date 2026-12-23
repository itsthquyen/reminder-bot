package vn.botnhacviec.nag.service;

import vn.botnhacviec.nag.dto.Nag;
import vn.botnhacviec.nag.dto.NagSetting;

import java.util.List;
import java.util.Optional;

/** Nhắc lại một lịch cho tới khi người dùng xong. */
public interface NagService {

    /** null thì lấy theo lựa chọn chung của người dùng. */
    Nag enable(long userId, long reminderId, Integer everyMinutes, Integer maxTimes);

    void disable(long reminderId);

    List<Nag> all(long userId);

    /** Lịch vừa tới giờ và đang được nhắc lại, mới nhất trước. */
    Optional<Nag> ringing(long userId);

    /** Dừng nhắc lần này. Lịch lặp thì buổi sau vẫn nhắc. */
    void stopRinging(long reminderId);

    void snooze(long reminderId, int minutes);

    NagSetting setting(long userId);

    void saveSetting(long userId, NagSetting setting);

    /** Gửi các lần nhắc lại đã tới giờ. Trả về số tin đã gửi. */
    int sendDue();
}
