package vn.botnhacviec.account.service;

import vn.botnhacviec.account.domain.WebSession;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Đăng nhập dashboard không cần mật khẩu:
 * <ol>
 *   <li>Nhắn /dangnhap cho bot → bot gửi link dùng 1 lần (sống 10 phút).</li>
 *   <li>Mở link → trình duyệt đổi link lấy phiên đăng nhập (30 ngày).</li>
 * </ol>
 * Hoặc mở dashboard dưới dạng Telegram Mini App → đăng nhập tự động bằng initData.
 * Chỉ lưu MÃ BĂM của token trong DB.
 */
public interface WebAuthService {

    /** Tạo link đăng nhập dùng một lần. Token nằm sau dấu # nên không bị ghi vào log của server. */
    String createLoginLink(Long userId);

    String dashboardUrl();

    /** Đổi link đăng nhập lấy phiên. Link chỉ dùng được một lần. */
    Optional<String> exchange(String loginToken);

    /** Đăng nhập từ Telegram Mini App. */
    Optional<String> telegram(String initData);

    /** Tìm người dùng theo token phiên (header Authorization: Bearer …). */
    Optional<Long> authenticate(String sessionToken);

    void logout(String sessionToken);

    /** Các phiên còn hạn, mới dùng nhất trước. */
    List<WebSession> sessions(long userId);

    void logoutAll(long userId);

    String newSession(Long userId, Instant now, boolean remember);
}
