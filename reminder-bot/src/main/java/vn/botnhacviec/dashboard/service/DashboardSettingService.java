package vn.botnhacviec.dashboard.service;

import vn.botnhacviec.dashboard.dto.MeDto;
import vn.botnhacviec.dashboard.dto.SettingsDto;

/** Thông tin tài khoản và cài đặt trên trang web. */
public interface DashboardSettingService {

    MeDto me(long uid);

    SettingsDto settings(long uid);

    SettingsDto updateSettings(long uid, String digest, String quietFrom, String quietTo);
}
