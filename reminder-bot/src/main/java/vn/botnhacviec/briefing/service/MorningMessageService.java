package vn.botnhacviec.briefing.service;

import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDateTime;

/** Cho nơi khác biết tin buổi sáng của một người sắp gửi hay chưa. */
public interface MorningMessageService {

    /** Sáng nay còn một tin buổi sáng chưa gửi và nó sẽ mang theo bản gom tin nóng. local là giờ của người đó. */
    boolean coming(AppUser user, LocalDateTime local);
}
