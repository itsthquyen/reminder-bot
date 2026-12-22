package vn.botnhacviec.user.service;

import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.ChannelAccount;
import vn.botnhacviec.user.domain.Workspace;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface UserService {

    /** Thông tin người đang nhắn tin. */
    record UserContext(AppUser user, ChannelAccount account, Workspace personal, boolean isNew) {
    }

    sealed interface LinkOutcome {
        record Linked(AppUser target) implements LinkOutcome {
        }

        record AlreadyLinked() implements LinkOutcome {
        }

        record Invalid() implements LinkOutcome {
        }
    }

    /** Dùng cho tin nhắn riêng (giữ tương thích). */
    UserContext resolve(Channel channel, String externalUserId, String externalChatId, String displayName);

    /**
     * Tìm người dùng theo tài khoản chat; chưa có thì tạo mới (người dùng + workspace cá nhân + vai trò OWNER).
     * Tin nhắn riêng: ghi nhận lần nhắn gần nhất và đánh dấu nhắn riêng được.
     * Tin trong nhóm: chỉ cập nhật tên, không đổi cuộc trò chuyện riêng.
     */
    UserContext resolve(IncomingMessage msg);

    /** Người được nhắc tên trong nhóm mà bot chưa gặp → tạo tài khoản (chưa nhắn riêng được). */
    UserContext resolveMentioned(Channel channel, String externalUserId, String displayName);

    Optional<ChannelAccount> findByUsername(Channel channel, String username);

    /** Ngữ cảnh người dùng khi thao tác từ web (không qua chat): tài khoản chính + workspace cá nhân. */
    UserContext contextOf(Long userId);

    Optional<AppUser> find(Long userId);

    List<ChannelAccount> accountsOf(Long userId);

    void updateBriefing(Long userId, LocalTime morning, LocalTime evening);

    AppUser updateDigest(Long userId, LocalTime digest);

    AppUser updateQuiet(Long userId, LocalTime from, LocalTime to);

    // ------------------------------------------------------------------ liên kết tài khoản

    /** Tạo mã 6 số để liên kết tài khoản ở nền tảng khác vào người dùng này. */
    String createLinkCode(Long userId);

    /**
     * Người dùng hiện tại ({@code current}) nhập mã của người dùng khác → gộp toàn bộ tài khoản, nhắc việc,
     * việc nhóm của {@code current} sang chủ của mã.
     */
    LinkOutcome redeemLinkCode(String code, UserContext current);
}
