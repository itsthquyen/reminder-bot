package vn.botnhacviec.pomodoro.constants;

public enum SessionStatus {
    RUNNING,
    PAUSED,
    RESTING,
    /** Vừa hết giờ, chờ người dùng nói làm tiếp hay thôi. */
    WAITING,
    DONE,
    STOPPED
}
