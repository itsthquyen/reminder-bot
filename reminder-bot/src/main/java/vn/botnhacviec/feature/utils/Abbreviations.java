package vn.botnhacviec.feature.utils;

import static vn.botnhacviec.feature.constants.AbbreviationWords.*;

/** Viết đủ các chữ hay gõ tắt, để mẫu câu chỉ cần viết một lần. */
public final class Abbreviations {


    private Abbreviations() {
    }

    /** Chữ "k" đứng sau số là nghìn đồng nên giữ nguyên. */
    public static String expand(String text) {
        return TOKEN.matcher(text).replaceAll(match -> {
            String word = match.group().toLowerCase();
            boolean thousand = word.equals("k") && match.start() > 1 && AFTER_NUMBER.matcher(text.substring(0, match.start())).matches();
            boolean name = match.group().equals("K") && IN_CAPITAL_NAME.matcher(text.substring(0, match.start())).matches();
            return thousand || name ? match.group() : WORDS.get(word);
        });
    }
}
