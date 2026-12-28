package vn.botnhacviec.user.dto;

import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;

/** Thông tin người đang nhắn tin. */
public record UserContext(AppUser user, ChannelAccount account, Workspace personal, boolean isNew) {
}
