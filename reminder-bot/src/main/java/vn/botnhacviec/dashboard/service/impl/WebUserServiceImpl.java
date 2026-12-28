package vn.botnhacviec.dashboard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.dashboard.constants.DashboardMessages;
import vn.botnhacviec.dashboard.service.WebUserService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.service.UserService;

@Service
public class WebUserServiceImpl implements WebUserService {

    private final UserService users;

    public WebUserServiceImpl(UserService users) {
        this.users = users;
    }

    @Override
    public AppUser user(long uid) {
        return users.find(uid).orElseThrow(() -> new ApiException(HttpCodes.UNAUTHORIZED, DashboardMessages.TAI_KHOAN_KHONG_CON_TON));
    }
}
