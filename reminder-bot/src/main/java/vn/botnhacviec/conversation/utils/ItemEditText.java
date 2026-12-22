package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.Optional;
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

    public static int position(String word, int size) {
        if (word.startsWith("cuoi")) return size;
        return switch (word.replaceFirst("^(thu|so) ", "")) {
            case "dau", "dau tien", "nhat" -> 1;
            case "hai" -> 2;
            case "ba" -> 3;
            case "tu", "bon" -> 4;
            case "nam" -> 5;
            case "sau" -> 6;
            case "bay" -> 7;
            case "tam" -> 8;
            case "chin" -> 9;
            case "muoi" -> 10;
            default -> Integer.parseInt(word.substring(word.indexOf(' ') + 1));
        };
    }

    public static Optional<OutgoingMessage> say(String body) {
        return Optional.of(OutgoingMessage.of(body));
    }

    private ItemEditText() {
    }
}
