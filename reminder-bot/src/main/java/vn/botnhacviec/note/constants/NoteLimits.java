package vn.botnhacviec.note.constants;

import java.time.Duration;

/** Giới hạn của ghi chú và trợ lý. */
public final class NoteLimits {

    private NoteLimits() {
    }

    public static final long MAX_AI_TOKENS = 16_000;
    /** Đoán một câu hay dịch một tiêu đề: quá mức này thì thôi, trả lời theo cách cũ. */
    public static final Duration AI_TASK_TIMEOUT = Duration.ofSeconds(25);
    public static final int NOTES_PER_PAGE = 10;
    public static final int LIST_PREVIEW = 300;
    public static final int MAX_LIST_REPLY = 3500;
    public static final int SEARCH_RESULTS = 5;
    public static final int SEARCH_PREVIEW = 600;
    public static final int MAX_REPLY = 3700;
    /** Số lời nhắc và việc gửi kèm cho trợ lý. */
    public static final int CONTEXT_ITEMS = 50;
    public static final int MAX_REMEMBERED_ANSWER = 500;
    public static final int CONTEXT_PREVIEW = 200;
    public static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;
}
