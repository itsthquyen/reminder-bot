package vn.botnhacviec.briefing.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.briefing.constants.MorningHours;
import vn.botnhacviec.briefing.service.MorningMessageService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDateTime;

@Service
public class MorningMessageServiceImpl implements MorningMessageService {

    private final AccountGuardService guard;

    public MorningMessageServiceImpl(AccountGuardService guard) {
        this.guard = guard;
    }

    @Override
    public boolean coming(AppUser user, LocalDateTime local) {
        boolean personal = user.getBriefingMorning() != null;
        var at = personal ? user.getBriefingMorning() : user.getDigestTime();
        if (!MorningHours.carriesNews(at) || local.toLocalDate().equals(user.getLastDigestOn())) return false;
        // Trong giờ yên lặng thì tin sáng cá nhân không gửi, đừng bắt bản gom chờ theo
        if (personal && user.isQuiet(at) || guard.suspended(user.getId())) return false;
        return local.isBefore(local.toLocalDate().atTime(at).plusMinutes(MorningHours.WINDOW_MINUTES));
    }
}
