package vn.botnhacviec.channel.constants;

import java.util.regex.Pattern;

/** Mẫu câu ItemActions dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ItemActionsPatterns {

    public static final Pattern ACTION = Pattern.compile("item:(note|reminder):(edit|delete):([1-9]\\d{0,17})");
    public static final Pattern MORE = Pattern.compile("more:(note|reminder):(\\d{1,7})");

    private ItemActionsPatterns() {
    }
}
