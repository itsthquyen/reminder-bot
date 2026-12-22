package vn.botnhacviec.channel.zalo.service;

import vn.botnhacviec.channel.zalo.ZaloApiClient;

/**
 * Quản lý access token của Zalo OA: lưu DB, tự làm mới trước khi hết hạn.
 * Refresh token chỉ dùng được MỘT lần → token mới được lưu ngay trong cùng transaction (có khóa dòng).
 */
public interface ZaloTokenService {

    /** Access token đang dùng được; sắp hết hạn thì làm mới trước. */
    String accessToken();

    /** Lưu token lấy được từ OAuth. */
    void store(ZaloApiClient.TokenResponse r);

    /** Làm mới nếu sắp hết hạn. Chạy định kỳ mỗi 30 phút. @return true nếu đã làm mới */
    boolean refreshIfNeeded();

    void refreshSafely();
}
