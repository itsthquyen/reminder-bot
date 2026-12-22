package vn.botnhacviec.conversation.utils;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

public final class MoneyMention {
    private static final Pattern P = Pattern.compile("\\d ?(?:k|tr\\d*k?|trieu|nghin|ngan|d|dong|₫)(?![\\p{L}\\d])");
    public static boolean has(String f) { return P.matcher(f).find(); }
}
