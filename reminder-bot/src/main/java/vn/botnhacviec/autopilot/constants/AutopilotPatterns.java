package vn.botnhacviec.autopilot.constants;

import java.util.regex.Pattern;

/** Câu bật tắt mọi việc bot tự làm, viết trên câu đã bỏ dấu. */
public final class AutopilotPatterns {

    private static final String ALL = "(?: (?:het|hoan toan|tat ca|het tat ca|moi thu|luon|di|nhe|nha|cho minh|giup minh))*";

    public static final Pattern ON = Pattern.compile("^(?:/tudong bat|(?:bat|mo|cho chay|chay) (?:che do )?tu dong" + ALL
            + "|(?:minh |toi )?(?:muon )?(?:bot )?tu dong (?:het|hoan toan|tat ca)" + ALL + ")$");
    public static final Pattern OFF = Pattern.compile("^(?:/tudong tat|(?:tat|dung|ngung|bo|huy|thoi) (?:che do )?tu dong" + ALL + ")$");
    public static final Pattern PANEL = Pattern.compile("^(?:/tudong|(?:xem |bang |che do )*tu dong|(?:bot |ban )?(?:dang )?tu (?:dong )?(?:lam|gui) (?:nhung )?(?:gi|viec gi)(?: vay| the)?"
            + "|(?:bot |ban )?(?:dang )?(?:bat|mo) (?:nhung )?(?:gi|thu gi|thong bao nao)(?: vay)?)$");

    private AutopilotPatterns() {
    }
}
