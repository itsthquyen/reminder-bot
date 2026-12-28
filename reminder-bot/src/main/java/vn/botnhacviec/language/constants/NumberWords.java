package vn.botnhacviec.language.constants;

import java.util.List;
import java.util.Map;

/** Chữ chỉ số và đơn vị tiền, gồm cả tiếng lóng. */
public final class NumberWords {

    /** Đơn vị tiền → bao nhiêu đồng. */
    private static final Map<String, Long> SCALES = Map.ofEntries(
            Map.entry("nghìn", 1_000L), Map.entry("ngàn", 1_000L), Map.entry("ngìn", 1_000L),
            Map.entry("nghin", 1_000L), Map.entry("ngan", 1_000L), Map.entry("k", 1_000L),
            Map.entry("lít", 100_000L), Map.entry("lốp", 100_000L), Map.entry("sọi", 100_000L),
            Map.entry("triệu", 1_000_000L), Map.entry("trieu", 1_000_000L), Map.entry("tr", 1_000_000L),
            Map.entry("củ", 1_000_000L), Map.entry("chẹo", 1_000_000L),
            Map.entry("tỷ", 1_000_000_000L), Map.entry("tỉ", 1_000_000_000L), Map.entry("tỏi", 1_000_000_000L));
    private static final List<String> DIGITS = List.of("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín");
    /** Cách đọc riêng khi đứng ở hàng đơn vị: "hai mốt", "ba lăm". */
    private static final Map<String, Integer> UNITS = Map.of("mốt", 1, "tư", 4, "lăm", 5, "nhăm", 5);

    private NumberWords() {
    }

    /** 0 nếu không phải đơn vị tiền. */
    public static long scale(String word) {
        return SCALES.getOrDefault(word, 0L);
    }

    /** Chữ số ở hàng đơn vị, -1 nếu không phải số. */
    public static int unit(String word) {
        return UNITS.getOrDefault(word, DIGITS.indexOf(word));
    }
}
