package vn.botnhacviec.conversation.constants;

/** Giới hạn khi đọc và trả lời tin nhắn. */
public final class ConversationLimits {

    private ConversationLimits() {
    }

    /** Tin dài hơn thì mời người dùng chia nhỏ. */
    public static final int MAX_INPUT = 4_000;
    public static final int AGENDA_DAYS = 30;
    public static final int MATCHES_SHOWN = 5;
    public static final int MAX_REPEATS_SCANNED = 40;
    public static final int AGENDA_LINES = 25;
    public static final int MAX_BUTTON_LABEL = 40;
    /** Từ giờ này “hôm nay” không còn là gợi ý hợp lý. */
    public static final int EVENING_HOUR = 19;
    public static final int MAX_UNSURE_TEXT = 200;
    public static final int MAX_QUOTE = 60;
    public static final int RECENT_ENTRIES = 20;
    public static final int MAX_TASK = 100;
    /** Múi giờ chỉ lệch nhau theo bội số 15 phút. */
    public static final int ZONE_STEP_MINUTES = 15;
    public static final int MAX_FOLLOW_UP = 90;
    public static final int MAX_ADDED_WORDS = 8;
    public static final int MAX_GROUP_TEXT = 1_000;
    public static final int GROUP_TASKS_SHOWN = 10;
    public static final int MAX_TITLE_SHOWN = 64;
    public static final int MAX_DELETE_LIST = 3600;
    public static final int MAX_MEDIA_TEXT = 2500;
    public static final int ENTRY_CHOICES = 4;
    public static final int MAX_LABEL_WORDS = 5;
    public static final int MAX_ENTRY_WORDS = 4;
    public static final int OLDER_ENTRIES = 50;
    public static final int MAX_PRICE_LABEL = 60;
    public static final int HEARD_PRICES = 3;
    public static final int MAX_PHRASE = 100;
    public static final int MAX_MEANING = 500;
    public static final int MAX_PHRASES = 100;
    /** Câu do AI đoán đúng: dài hơn câu tự dạy vì là câu kể thật. */
    public static final int MAX_AI_PHRASE = 300;
    public static final int MAX_AI_PHRASES = 200;
    public static final int PHRASES_PER_PAGE = 5;
    public static final int REMINDERS_SHOWN = 20;
    public static final int MAX_REMINDER = 500;
    public static final int FREE_TIMES_FIRST = 5;
    public static final int FREE_TIMES_SHOWN = 8;
    /** Hai lịch cách nhau ít hơn thế này thì coi là trùng. */
    public static final int SLOT_MINUTES = 30;
    public static final int REMINDER_CHOICES = 6;
    public static final int MAX_REMINDER_WORDS = 5;
    public static final int REMINDER_LINES = 8;
    public static final int MAX_SHORT_REPLY = 40;
    /** “Thôi” trong khoảng này là bỏ lời nhắc vừa đặt. */
    public static final long UNDO_SECONDS = 120;
    public static final int MAX_SHARED_PHRASE = 300;
    public static final int MAX_CATEGORY_WORDS = 3;
    public static final int MAX_SPLIT_TEXT = 200;
    public static final int MAX_EVERYDAY_TEXT = 120;
    public static final int MAX_PHRASE_TEXT = 400;
    /** Số câu người dùng gửi để dạy bot hiện ở trang quản trị. */
    public static final int SHARED_PHRASES_SHOWN = 200;
}
