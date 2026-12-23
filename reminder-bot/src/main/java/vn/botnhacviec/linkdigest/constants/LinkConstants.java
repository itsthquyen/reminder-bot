package vn.botnhacviec.linkdigest.constants;

import java.time.Duration;
import java.util.Set;

public final class LinkConstants {

    public static final int MAX_REDIRECTS = 3;
    public static final long MAX_BYTES = 2L * 1024 * 1024;
    public static final Duration TIMEOUT = Duration.ofSeconds(10);
    /** Tên chung chung, không mang thông tin của người dùng hay của máy chủ. */
    public static final String AGENT = "Mozilla/5.0 (compatible; LinkPreview/1.0)";
    public static final String ACCEPT = "text/html,text/plain;q=0.8";
    /** Trang luôn đòi đăng nhập nên không cần thử. */
    public static final Set<String> LOGIN_SITES = Set.of("facebook.com", "fb.com", "instagram.com", "zalo.me", "chat.zalo.me", "messenger.com", "docs.google.com", "drive.google.com");
    public static final int SHORT_POINTS = 2;
    public static final int NORMAL_POINTS = 4;
    public static final int LONG_POINTS = 8;
    public static final int MAX_POINTS = 10;
    public static final int MAX_SENTENCE = 280;
    public static final int MIN_SENTENCE = 25;
    public static final int MAX_PARAGRAPHS = 400;
    public static final int REMEMBERED_PAGES = 200;
    public static final int MIN_PASTED = 200;

    // bước ngữ cảnh; giá trị là "số ý|đường dẫn"
    public static final String READ_STEP = "READ";
    public static final String BLOCKED_STEP = "BLOCKED";
    public static final String PASTE_STEP = "PASTE";
    public static final String OFFER_STEP = "OFFER";
    public static final String SEPARATOR = "|";

    private LinkConstants() {
    }
}
