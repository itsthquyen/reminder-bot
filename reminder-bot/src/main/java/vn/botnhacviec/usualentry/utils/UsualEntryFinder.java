package vn.botnhacviec.usualentry.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.usualentry.constants.UsualEntryConstants;
import vn.botnhacviec.usualentry.dto.PastEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Tìm khoản lặp lại: cùng tên (không kể dấu và chữ hoa) và cùng số tiền. */
public final class UsualEntryFinder {

    private record Same(String name, long amount) {
    }

    private UsualEntryFinder() {
    }

    private static Same key(PastEntry entry) {
        return new Same(ChatLanguage.fold(entry.label()).strip(), entry.amount());
    }

    /** Khoản quen, lặp nhiều đứng trước; bằng nhau thì khoản ghi gần đây hơn. entries phải xếp mới nhất trước. */
    public static List<PastEntry> usual(List<PastEntry> entries) {
        Map<Same, List<PastEntry>> groups = entries.stream().collect(Collectors.groupingBy(UsualEntryFinder::key, LinkedHashMap::new, Collectors.toList()));
        return groups.values().stream().filter(same -> same.size() >= UsualEntryConstants.TIMES)
                .sorted(Comparator.comparingInt((List<PastEntry> same) -> same.size()).reversed()).map(List::getFirst).toList();
    }

    /** Những khoản chưa có trong ngày này. Hai ly cà phê hôm qua mà hôm nay mới ghi một thì vẫn còn một. */
    public static List<PastEntry> missing(List<PastEntry> wanted, List<PastEntry> already) {
        List<Same> done = already.stream().map(UsualEntryFinder::key).collect(Collectors.toCollection(ArrayList::new));
        return wanted.stream().filter(entry -> !done.remove(key(entry))).toList();
    }

    /** Mỗi khoản một nút, dù hôm đó ghi mấy lần. */
    public static List<PastEntry> distinct(List<PastEntry> entries) {
        Set<Same> seen = new HashSet<>();
        return entries.stream().filter(entry -> seen.add(key(entry))).toList();
    }
}
