package vn.botnhacviec.feature.constants;

/** Các tính năng trong kế hoạch 17. Thứ tự khai báo là thứ tự được đọc câu trước. */
public enum FeatureKind {
    /** Đứng đầu: sau “góp ý:” là lời của người dùng, có nhắc tới giá vàng hay nợ nần cũng không phải nhờ việc đó. */
    FEEDBACK("feedback"),
    TEAM_TASK("team-task"),
    TEAM_POLL("team-poll"),
    TEAM_FUND("team-fund"),
    NAG("nag"),
    MEDICINE("medicine"),
    TRANSFER_QR("transfer-qr"),
    BANK_FEED("bank-feed"),
    BANK_STATEMENT("bank-statement"),
    /** Bảng các khoản bot tự ghi, và khoản trả đều hằng tháng. */
    AUTO_LEDGER("auto-ledger"),
    FIXED_COST("fixed-cost"),
    USUAL_ENTRY("usual-entry"),
    RENT("rent"),
    VEHICLE("vehicle"),
    POMODORO("pomodoro"),
    TIMETABLE("timetable"),
    RAIN_ALERT("rain-alert"),
    WEATHER_RULE("weather-rule"),
    /** Đứng trước các món có danh sách, vì “đọc danh sách đi chợ” là nhờ đọc thành tiếng. */
    VOICE_REPLY("voice-reply"),
    MARKET_PRICE("market-price"),
    HEALTH_METRIC("health-metric"),
    FLASHCARD("flashcard"),
    SHARED_LIST("shared-list"),
    SHOPPING("shopping"),
    KEEPING_PLACE("keeping-place"),
    HOUSEHOLD("household"),
    UNUSUAL_SPENDING("unusual-spending"),
    MONEY_REPORT("money-report"),
    DAILY_ALLOWANCE("daily-allowance"),
    CALENDAR_FEED("calendar-feed"),
    WEB_APP("web-app"),
    LINK_DIGEST("link-digest"),
    MESSAGE_DRAFT("message-draft"),
    AI_HELP("ai-help"),
    JOURNAL("journal"),
    AUTOPILOT("autopilot"),
    /** Đứng cuối: “theo dõi thêm …” chỉ là của tin nóng khi không tính năng nào khác nhận. */
    NEWS_WATCH("news-watch");

    private final String key;

    FeatureKind(String key) {
        this.key = key;
    }

    /** Tên dùng trong cấu hình app.features.disabled để tắt riêng một tính năng. */
    public String key() {
        return key;
    }
}
