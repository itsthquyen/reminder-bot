package vn.botnhacviec.feature.utils;

import java.util.Map;
import java.util.regex.Pattern;

/** Viết đủ các chữ hay gõ tắt, để mẫu câu chỉ cần viết một lần. */
public final class Abbreviations {

    private static final Map<String, String> WORDS = Map.ofEntries(
            Map.entry("r", "rồi"), Map.entry("ko", "không"), Map.entry("k", "không"), Map.entry("hok", "không"), Map.entry("hông", "không"),
            Map.entry("khong", "không"), Map.entry("dc", "được"), Map.entry("đc", "được"), Map.entry("mk", "mình"), Map.entry("mik", "mình"),
            Map.entry("bn", "bao nhiêu"), Map.entry("nhiu", "nhiêu"), Map.entry("vs", "với"), Map.entry("j", "gì"), Map.entry("hnay", "hôm nay"),
            Map.entry("nhg", "những"), Map.entry("thg", "tháng"), Map.entry("ng", "người"), Map.entry("ngmai", "ngày mai"), Map.entry("trc", "trước"));
    private static final Pattern TOKEN = Pattern.compile("(?iuU)(?<![\\p{L}\\d/.])(?:" + String.join("|", WORDS.keySet()) + ")(?![\\p{L}\\d/])");

    private Abbreviations() {
    }

    /** Chữ "k" đứng sau số là nghìn đồng nên giữ nguyên. */
    public static String expand(String text) {
        return TOKEN.matcher(text).replaceAll(match -> {
            String word = match.group().toLowerCase();
            boolean thousand = word.equals("k") && match.start() > 1 && text.substring(0, match.start()).matches("(?s).*\\d ?$");
            return thousand ? match.group() : WORDS.get(word);
        });
    }
}
