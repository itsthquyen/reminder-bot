package vn.botnhacviec.dashboard.service;

import vn.botnhacviec.user.domain.AppUser;

/** Người đang dùng trang web. */
public interface WebUserService {

    /** Báo lỗi 401 khi tài khoản không còn. */
    AppUser user(long uid);
}
