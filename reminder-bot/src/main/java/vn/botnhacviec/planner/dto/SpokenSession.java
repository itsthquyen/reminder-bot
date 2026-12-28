package vn.botnhacviec.planner.dto;

import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

/** Ai đang nói, ở đâu. {@code group} là null khi nhắn riêng. */
public record SpokenSession(UserContext user, Workspace group, String chat) {

    public long account() {
        return user.account().getId();
    }

    public long here() {
        return group == null ? user.personal().getId() : group.getId();
    }
}
