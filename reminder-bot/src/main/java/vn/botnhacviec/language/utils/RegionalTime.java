package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.RegionalTimeWords;

/** “Tháng ni tui xài mấy” → “tháng này tui xài mấy”. */
public final class RegionalTime {

    private RegionalTime() {
    }

    public static String standard(String text) {
        if (RegionalTimeWords.KEEP_AS_IS.matcher(text).matches()) return text;
        String out = text;
        for (var word : RegionalTimeWords.WORDS) out = word.said().matcher(out).replaceAll(word.standard());
        return out;
    }
}
