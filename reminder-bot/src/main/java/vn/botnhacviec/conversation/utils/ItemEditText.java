package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.constants.ItemEditTextPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.Optional;

public final class ItemEditText {



    public static String replaceValue(String old, String value) {
        if (old == null) return value;
        String original = TextNormalizer.nfc(old);
        String before = ChatLanguage.fold(original);
        String after = ChatLanguage.fold(value);
        if (after.startsWith("toan bo ")) return value.substring(8).strip();
        if (ChatIntent.detect(value) == ChatIntent.SAVE || ItemEditTextPatterns.LA.matcher(after).matches()) return value;
        var split = ItemEditTextPatterns.ASSIGN.matcher(before);
        if (split.find() && !before.startsWith("http") && !ItemEditTextPatterns.REPLACE_VALUE_PATTERN.matcher(before.substring(0, split.start())).matches()) {
            return original.substring(0, split.end()) + value;
        }
        var place = ItemEditTextPatterns.DE_GUI_CAT_NAM.matcher(before);
        if (place.find()) {
            var floor = ItemEditTextPatterns.TANG.matcher(before);
            if (floor.find() && ItemEditTextPatterns.REPLACE_VALUE_PATTERN_2.matcher(after).matches()) return original.substring(0, floor.start() + 5) + value;
            return original.substring(0, place.end()) + value;
        }
        var last = ItemEditTextPatterns.REPLACE_VALUE_PATTERN_3.matcher(before);
        if (last.find() && ItemEditTextPatterns.MK_MAT_KHAU_PASS.matcher(before).matches()) {
            return original.substring(0, last.start()) + " " + value;
        }
        return value;
    }

    public static int position(String word, int size) {
        if (word.startsWith("cuoi")) return size;
        return switch (ItemEditTextPatterns.THU_SO.matcher(word).replaceFirst("")) {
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
