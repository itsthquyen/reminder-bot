package vn.botnhacviec.team.service;

import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import java.time.Instant;
import java.util.Optional;

/** Nhóm chat, thành viên và cuộc trò chuyện của nhóm. */
public interface GroupMembershipService {

    /** Tạo không gian nhóm ở lần đầu gặp. */
    Workspace ensureGroup(Channel channel, String chatId, String title, AppUser actor);

    void ensureMember(Long workspaceId, Long userId, WorkspaceMember.Role role, Instant now);

    /** Bot bị xóa khỏi nhóm. */
    void deactivate(Channel channel, String chatId);

    Optional<WorkspaceChat> chatOf(Long workspaceId);
}
