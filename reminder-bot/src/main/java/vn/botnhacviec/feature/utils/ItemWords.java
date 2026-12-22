package vn.botnhacviec.feature.utils;

import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Tách và tìm tên món trong câu nói. Hàm thuần. */
public final class ItemWords {

    private ItemWords() {
    }

    /** “trứng, 2 hộp sữa và gạo” → [trứng, 2 hộp sữa, gạo]. */
    public static List<String> split(String text) {
        var out = new ArrayList<String>();
        for (String part : ItemWordPatterns.SEPARATOR.split(text)) {
            String item = ItemWordPatterns.EDGE_WORDS.matcher(part.strip()).replaceAll("").strip();
            if (!item.isEmpty()) out.add(item);
        }
        return out;
    }

    /** Mục có tên khớp với lời nhắc tới: trùng hẳn trước, rồi tới chứa nhau. Rỗng nếu không có hoặc không chắc. */
    public static <T> Optional<T> find(List<T> items, Function<T, String> title, String mention) {
        String wanted = ChatLanguage.fold(mention).strip();
        if (wanted.length() < 2) return Optional.empty();
        var exact = items.stream().filter(i -> ChatLanguage.fold(title.apply(i)).equals(wanted)).toList();
        if (!exact.isEmpty()) return Optional.of(exact.getFirst());
        var near = items.stream().filter(i -> {
            String name = " " + ChatLanguage.fold(title.apply(i)) + " ";
            return name.contains(" " + wanted + " ") || (" " + wanted + " ").contains(name);
        }).toList();
        return near.size() == 1 ? Optional.of(near.getFirst()) : Optional.empty();
    }

    /** “cái đầu”, “cái thứ hai”, “cái cuối” → vị trí từ 0, hoặc -1. */
    public static int ordinal(String folded, int size) {
        var match = ItemWordPatterns.ORDINAL.matcher(folded);
        if (!match.find()) return -1;
        String word = match.group(1);
        int index = switch (word) {
            case "dau", "dau tien", "nhat", "1" -> 0;
            case "hai", "nhi", "2" -> 1;
            case "ba", "3" -> 2;
            case "tu", "4" -> 3;
            case "nam", "5" -> 4;
            default -> size - 1;
        };
        return index >= 0 && index < size ? index : -1;
    }
}
