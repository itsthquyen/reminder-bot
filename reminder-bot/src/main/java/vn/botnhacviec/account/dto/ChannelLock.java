package vn.botnhacviec.account.dto;

/** Trạng thái khóa PIN của một kênh chat. */
public record ChannelLock(String channel, long unlockedUntil, boolean secured) {
}
