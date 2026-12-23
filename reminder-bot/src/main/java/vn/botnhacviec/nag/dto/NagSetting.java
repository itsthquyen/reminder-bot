package vn.botnhacviec.nag.dto;

/** Lựa chọn chung của một người: lịch mới có tự nhắc lại không, bao lâu một lần, đêm có nhắc không. */
public record NagSetting(boolean enabled, int everyMinutes, boolean quietNight) {
}
