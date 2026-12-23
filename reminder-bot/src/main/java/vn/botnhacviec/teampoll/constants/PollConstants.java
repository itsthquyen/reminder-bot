package vn.botnhacviec.teampoll.constants;

import java.time.Duration;

public final class PollConstants {

    public static final int MIN_OPTIONS = 2;
    public static final int MAX_OPTIONS = 12;
    public static final int MAX_TITLE = 80;
    public static final int MAX_QUESTION = 200;
    /** Quá lâu thì con số trơn trong nhóm không còn là phiếu nữa; nút bấm vẫn dùng được. */
    public static final Duration TEXT_VOTES_FOR = Duration.ofHours(24);

    public static final String TALK_STEP = "TALK";
    public static final String RESTART_STEP = "RESTART";
    public static final String REMOVE_STEP = "REMOVE";

    private PollConstants() {
    }
}
