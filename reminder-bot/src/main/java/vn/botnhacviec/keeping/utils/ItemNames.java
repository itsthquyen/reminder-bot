package vn.botnhacviec.keeping.utils;

import vn.botnhacviec.keeping.constants.KeepingPatterns;
import vn.botnhacviec.keeping.constants.KeepingSynonyms;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/** So tên món đồ, hiểu các tên gọi khác nhau. */
public final class ItemNames {

    private ItemNames() {
    }

    public static boolean same(String a, String b) {
        return ChatLanguage.fold(a).equals(ChatLanguage.fold(b));
    }

    /** Món khớp nhất với lời nhắc tới. Rỗng nếu không món nào khớp hoặc hai món khớp ngang nhau. */
    public static <T> Optional<T> best(List<T> items, Function<T, String> name, String mention) {
        String wanted = ChatLanguage.fold(mention).strip();
        T found = null;
        int best = 0;
        boolean tie = false;
        for (T item : items) {
            int score = score(ChatLanguage.fold(name.apply(item)), wanted);
            if (score > best) {
                best = score;
                found = item;
                tie = false;
            } else if (score == best && score > 0) tie = true;
        }
        return tie ? Optional.empty() : Optional.ofNullable(found);
    }

    private static int score(String name, String wanted) {
        if (name.equals(wanted)) return 100;
        if (group(name) >= 0 && group(name) == group(wanted)) return 90;
        if (contains(name, wanted) || contains(wanted, name)) return 80;
        Set<String> a = words(name);
        Set<String> b = words(wanted);
        if (a.isEmpty() || b.isEmpty()) return 0;
        var shared = new HashSet<>(a);
        shared.retainAll(b);
        // Phải trùng trọn một bên, nếu không “máy ảnh” sẽ khớp với “máy khoan”
        return shared.size() == a.size() || shared.size() == b.size() ? 40 + shared.size() : 0;
    }

    private static boolean contains(String text, String part) {
        return part.length() > 2 && (" " + text + " ").contains(" " + part + " ");
    }

    private static int group(String name) {
        for (int i = 0; i < KeepingSynonyms.GROUPS.size(); i++) for (String alias : KeepingSynonyms.GROUPS.get(i))
            if (name.equals(alias) || alias.length() > 3 && contains(name, alias)) return i;
        return -1;
    }

    private static Set<String> words(String name) {
        return new HashSet<>(Arrays.stream(KeepingPatterns.FILLER.matcher(name).replaceAll(" ").strip().split("\\s+")).filter(w -> !w.isBlank()).toList());
    }
}
