package vn.botnhacviec.feature.constants;

import java.util.regex.Pattern;

/** Từ đệm ở đầu, cuối câu và dấu câu cuối, đọc trên câu còn dấu. */
public final class FeatureMessagePatterns {

    public static final Pattern LEADING = Pattern.compile("(?iuU)^(?:(?:ê|ờ|ờm|ừm|ừ|à|này|ơ|bot ơi|bot oi|ad ơi|à mà|nè|um|uh|oi|a(?= [a-z ,]*$)|e(?= [a-z ,]*$)|nay(?= [a-z ,]*$)|o(?= [a-z ,]*$))[, ]+)+");
    public static final Pattern TRAILING = Pattern.compile(
            "(?iuU)(?:[, ]+(?:nhé|nhe|nha|nhá|nghen|hen|nghe bot|nghe|ạ|nhỉ|nhi|giùm cái|gium cai|giúp mình|giup minh|giùm mình|gium minh|giùm|gium|giúp|giup|với|voi|bot ơi|đi bot|di bot|ta))+$");
    public static final Pattern END_MARKS = Pattern.compile("[.!?…]+$");
    public static final Pattern SPACES = Pattern.compile("\\s+");

    private FeatureMessagePatterns() {
    }
}
