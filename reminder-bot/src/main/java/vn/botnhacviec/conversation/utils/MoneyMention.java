package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.constants.MoneyMentionPatterns;

import java.time.*;
import java.util.*;

public final class MoneyMention {
    public static boolean has(String f) { return MoneyMentionPatterns.P.matcher(f).find(); }
}
