package vn.botnhacviec.aihelp.constants;

import java.util.regex.Pattern;

/** Mẫu để nhận ra số và ô trống trong câu đã học. */
public final class PhraseTemplatePatterns {

    public static final Pattern SPACES = Pattern.compile("\\s+");
    public static final Pattern ENDING = Pattern.compile("[ .,!?…]+$");
    /** Một con số, trừ số nằm trong chỗ che như [TEN1]. */
    public static final Pattern NUMBER = Pattern.compile("(?<!\\[[A-Za-z]{2,4}\\d{0,3})\\d+(?:[.,]\\d+)*");
    public static final String ANY_NUMBER = "(\\d+(?:[.,]\\d+)*)";
    public static final Pattern SLOT = Pattern.compile("\\{(\\d)}");
    public static final String SLOT_TEXT = "{%d}";

    private PhraseTemplatePatterns() {
    }
}
