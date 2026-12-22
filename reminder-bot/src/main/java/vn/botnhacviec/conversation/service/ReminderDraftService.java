package vn.botnhacviec.conversation.service;

import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

/** Bản nháp theo tài khoản. Giữ mốc giờ đã xem trước kể cả khi xác nhận qua nửa đêm. */
public interface ReminderDraftService {

    record Draft(long user, String content, LocalDateTime at, String zone, boolean automatic, String token) {}

    void clear(long account);

    Draft take(long uid,long account);

    /** Có bản nháp ghi chú hoặc lịch đang chờ xác nhận. */
    boolean pending(long account);

    String voice(AppUser u,long account,String raw);

    String auto(AppUser u,long account,String text);

    /** Giờ trống của một ngày, có thể chỉ xét một buổi. */
    String freeTimes(AppUser u, LocalDate date, String part);

    boolean stillFree(AppUser u,LocalDateTime at);

    String conflict(AppUser u,LocalDateTime at);

    String conflict(AppUser u,LocalDateTime at,Long ignoreId);
}
