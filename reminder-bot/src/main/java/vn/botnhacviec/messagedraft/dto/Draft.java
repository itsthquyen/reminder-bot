package vn.botnhacviec.messagedraft.dto;

import vn.botnhacviec.messagedraft.constants.DraftKind;
import vn.botnhacviec.messagedraft.constants.DraftTone;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tin đang soạn. Mọi chi tiết nằm trong details theo tên chỗ điền của mẫu.
 *
 * @param index  đang dùng mẫu thứ mấy, từ 0
 * @param extras câu người dùng nhờ thêm
 */
public record Draft(DraftKind kind, DraftTone tone, int index, Map<String, String> details, List<String> extras) {

    public static final String TO = "to";
    public static final String NAME = "name";
    public static final String ME = "me";
    public static final String WHEN = "when";
    public static final String REASON = "reason";
    public static final String AMOUNT = "amount";
    public static final String DUE = "due";
    public static final String OCCASION = "occasion";
    public static final String TASK = "task";
    /** Lựa chọn cách viết, không phải chỗ điền. */
    public static final String EMOJI = "emoji";
    public static final String MAX_WORDS = "maxWords";
    public static final String DROP_LAST = "dropLast";

    private static final String FIELD = "\u001f";
    private static final String PAIR = "\u001e";

    public static Draft of(DraftKind kind, DraftTone tone) {
        return new Draft(kind, tone, 0, Map.of(), List.of());
    }

    public Draft with(String name, String value) {
        var copy = new LinkedHashMap<>(details);
        if (value == null || value.isBlank()) copy.remove(name);
        else copy.put(name, value);
        return new Draft(kind, tone, index, copy, extras);
    }

    public Draft tone(DraftTone value) {
        return new Draft(kind, value, 0, details, extras);
    }

    public Draft index(int value) {
        return new Draft(kind, tone, value, details, extras);
    }

    public Draft plus(String extra) {
        var copy = new ArrayList<>(extras);
        copy.add(extra);
        return new Draft(kind, tone, index, details, copy);
    }

    public String get(String name) {
        return details.getOrDefault(name, "");
    }

    public String pack() {
        var parts = new ArrayList<>(List.of(kind.name(), tone.name(), Integer.toString(index)));
        details.forEach((k, v) -> parts.add(k + PAIR + v));
        extras.forEach(e -> parts.add(PAIR + e));
        return String.join(FIELD, parts);
    }

    public static Draft unpack(String packed) {
        String[] parts = packed.split(FIELD, -1);
        var details = new LinkedHashMap<String, String>();
        var extras = new ArrayList<String>();
        for (int i = 3; i < parts.length; i++) {
            String[] pair = parts[i].split(PAIR, 2);
            if (pair[0].isEmpty()) extras.add(pair[1]);
            else details.put(pair[0], pair[1]);
        }
        return new Draft(DraftKind.valueOf(parts[0]), DraftTone.valueOf(parts[1]), Integer.parseInt(parts[2]), details, extras);
    }
}
