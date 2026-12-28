package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.reminder.service.ReminderService.Action;

import java.util.Optional;

/**
 * Mã hóa dữ liệu nút bấm thật ngắn (Telegram giới hạn 64 byte): "d:123" = Xong nhắc 123.
 */
public final class CallbackData {

    private CallbackData() {
    }

    public record Parsed(Action action, long reminderId) {
    }

    public static String encode(Action action, long reminderId) {
        return prefix(action) + ":" + reminderId;
    }

    public static Optional<Parsed> decode(String data) {
        if (data == null) {
            return Optional.empty();
        }
        int i = data.indexOf(':');
        if (i <= 0) {
            return Optional.empty();
        }
        Action a = switch (data.substring(0, i)) {
            case "d" -> Action.DONE;
            case "s10" -> Action.SNOOZE_10;
            case "s60" -> Action.SNOOZE_60;
            case ConversationWords.TM -> Action.TOMORROW;
            case "c" -> Action.CANCEL;
            default -> null;
        };
        if (a == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Parsed(a, Long.parseLong(data.substring(i + 1))));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static String prefix(Action a) {
        return switch (a) {
            case DONE -> "d";
            case SNOOZE_10 -> "s10";
            case SNOOZE_60 -> "s60";
            case TOMORROW -> "tm";
            case CANCEL -> "c";
        };
    }
}
