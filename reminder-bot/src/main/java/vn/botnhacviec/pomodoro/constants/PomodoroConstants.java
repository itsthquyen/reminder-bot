package vn.botnhacviec.pomodoro.constants;

public final class PomodoroConstants {

    public static final int MINUTES = 25;
    public static final int REST_MINUTES = 5;
    public static final int MIN_MINUTES = 1;
    public static final int MAX_MINUTES = 240;
    public static final int MAX_ROUNDS = 12;
    public static final int MAX_GOAL_MINUTES = 16 * 60;
    /** Hiệp ngắn hơn chừng này thì không tính vào thống kê. */
    public static final int MIN_COUNTED_MINUTES = 5;

    private PomodoroConstants() {
    }
}
