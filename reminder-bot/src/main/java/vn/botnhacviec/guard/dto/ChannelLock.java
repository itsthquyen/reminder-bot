package vn.botnhacviec.guard.dto;

/** Trạng thái khóa PIN của một kênh chat. */
public record ChannelLock(String channel, long unlockedUntil, boolean secured) {
}
