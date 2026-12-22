package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.regex.Pattern;

public final class ItemEditText {

    public static final String DELETE_BUTTON = "del:";

    public static final Pattern ASSIGN = Pattern.compile("\\s+la\\s+|\\s*[:=]\\s*");

    public static String replaceValue(String old, String value) {
        if (old == null) return value;
        String original = TextNormalizer.nfc(old);
        String before = ChatLanguage.fold(original);
        String after = ChatLanguage.fold(value);
        if (after.startsWith("toan bo ")) return value.substring(8).strip();
        if (ChatIntent.detect(value) == ChatIntent.SAVE || after.matches(".*\\s+la\\s+.+")) return value;
        var split = ASSIGN.matcher(before);
        if (split.find() && !before.startsWith("http") && !before.substring(0, split.start()).matches(".*\\d$")) {
            return original.substring(0, split.end()) + value;
        }
        var place = Pattern.compile("\\b(?:de|gui|cat|nam) (?:o |tai |trong |tren |duoi )?").matcher(before);
        if (place.find()) {
            var floor = Pattern.compile("\\btang \\S+$").matcher(before);
            if (floor.find() && after.matches("[a-z]?\\d+")) return original.substring(0, floor.start() + 5) + value;
            return original.substring(0, place.end()) + value;
        }
        var last = Pattern.compile("\\s+\\S+$").matcher(before);
        if (last.find() && before.matches("^(?:mk|mat khau|pass|sdt|stk|email|sn|sinh nhat|ma cua|so dien thoai) .+")) {
            return original.substring(0, last.start()) + " " + value;
        }
        return value;
    }

    private ItemEditText() {
    }
}
