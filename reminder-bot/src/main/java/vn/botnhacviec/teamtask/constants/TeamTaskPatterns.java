package vn.botnhacviec.teamtask.constants;

import java.util.regex.Pattern;

/** Giao việc trong nhóm bằng tên thường, không cần gắn @. */
public final class TeamTaskPatterns {

    public static final Pattern ASSIGN = Pattern.compile("^(?:giao|phan cong)(?: viec)?(?: cho)? (.+)$");
    public static final Pattern DUE_WORDS = Pattern.compile("(?iuU)[, ]+(?:hạn chót|hạn cuối|hạn|deadline|trước)(?: là)?(?=\\s)");
    /** Tên người dài tối đa bấy nhiêu tiếng. */
    public static final int MAX_NAME_WORDS = 4;

    private TeamTaskPatterns() {
    }
}
