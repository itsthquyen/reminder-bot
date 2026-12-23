package vn.botnhacviec.nag.repository;

import vn.botnhacviec.nag.dto.Nag;
import vn.botnhacviec.nag.dto.NagSetting;

import java.util.List;
import java.util.Optional;

/** Bảng reminder_nag và reminder_nag_setting. */
public interface NagRepository {

    void save(Nag nag);

    Optional<Nag> find(long reminderId);

    List<Nag> findByUser(long userId);

    /** Các lần nhắc lại đã tới giờ, cũ nhất trước. */
    List<Nag> findDue(long now, int limit);

    /** Đặt giờ nhắc kế tiếp nếu chưa ai xử lý lần này. false nghĩa là tiến trình khác đã lấy. */
    boolean advance(Nag seen, int sentCount, Long nextAt);

    void updateNext(long reminderId, int sentCount, Long nextAt);

    void delete(long reminderId);

    Optional<NagSetting> findSetting(long userId);

    void saveSetting(long userId, NagSetting setting);
}
