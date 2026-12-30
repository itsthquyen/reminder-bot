package vn.botnhacviec.webpush.repository;

import vn.botnhacviec.webpush.dto.PushDevice;
import vn.botnhacviec.webpush.dto.PushKeys;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Bảng web_push_key và web_push_device. */
public interface WebPushRepository {

    Optional<PushKeys> findKeys();

    void saveKeys(PushKeys keys);

    List<PushDevice> findDevices(long userId);

    /** Máy đã đăng ký cho người khác thì chuyển sang người đang đăng nhập. */
    void save(long userId, PushDevice device, Instant now);

    void delete(long userId, String endpoint);
}
