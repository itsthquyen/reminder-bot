package vn.botnhacviec.nag.dto;

/** Một lịch đang bật nhắc tới khi xong. nextAt khác null là đang nhắc lại cho lần vừa tới giờ. */
public record Nag(long reminderId, long userId, int everyMinutes, int maxTimes, int sentCount, Long nextAt) {

    public boolean ringing() {
        return nextAt != null;
    }
}
