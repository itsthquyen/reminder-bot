package vn.botnhacviec.autopilot.repository;

import java.time.LocalDate;

/** Bảng autopilot_invite. */
public interface InvitationRepository {

    /** Giành quyền mời. False nếu người này đã được mời. */
    boolean claim(long userId, LocalDate day);
}
