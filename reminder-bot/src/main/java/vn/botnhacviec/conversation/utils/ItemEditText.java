package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.constants.ConversationWords;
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
        if (after.startsWith(ConversationWords.TOAN_BO_)) return value.substring(8).strip();
        if (ChatIntent.detect(value) == ChatIntent.SAVE || ItemEditTextPatterns.LA.matcher(after).matches()) return value;
        var split = ItemEditTextPatterns.ASSIGN.matcher(before);
        if (split.find() && !before.startsWith(ConversationWords.HTTP)
                && !ItemEditTextPatterns.REPLACE_VALUE_PATTERN.matcher(before.substring(0, split.start())).matches()) {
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
        if (word.startsWith(ConversationWords.CUOI)) return size;
        return switch (ItemEditTextPatterns.THU_SO.matcher(word).replaceFirst("")) {
            case ConversationWords.DAU, ConversationWords.DAU_TIEN, ConversationWords.NHAT -> 1;
            case ConversationWords.HAI -> 2;
            case ConversationWords.BA -> 3;
            case ConversationWords.TU, ConversationWords.BON -> 4;
            case ConversationWords.NAM -> 5;
            case ConversationWords.SAU -> 6;
            case ConversationWords.BAY -> 7;
            case ConversationWords.TAM -> 8;
            case ConversationWords.CHIN -> 9;
            case ConversationWords.MUOI -> 10;
            default -> Integer.parseInt(word.substring(word.indexOf(' ') + 1));
        };
    }

    public static Optional<OutgoingMessage> say(String body) {
        return Optional.of(OutgoingMessage.of(body));
    }

    private ItemEditText() {
    }
}
