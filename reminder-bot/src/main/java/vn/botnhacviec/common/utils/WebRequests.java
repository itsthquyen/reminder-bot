package vn.botnhacviec.common.utils;

import jakarta.servlet.http.HttpServletRequest;

/** Những gì mọi API của trang web cần biết về người đang gọi. */
public final class WebRequests {

    /** Thuộc tính của request, giữ mã người dùng sau khi đã kiểm tra phiên. */
    public static final String USER_ID = "webUserId";
    private static final String BEARER = "Bearer ";

    private WebRequests() {
    }

    /** Mã phiên trong header "Authorization: Bearer ...", null nếu không có. */
    public static String bearer(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length()) ? header.substring(BEARER.length()) : null;
    }
}
