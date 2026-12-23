package vn.botnhacviec.feature.constants;

import java.util.Map;
import java.util.regex.Pattern;

/** Chữ viết tắt hay gặp khi nhắn tin. */
public final class AbbreviationWords {

    public static final Map<String, String> WORDS = Map.ofEntries(
            Map.entry("r", "rồi"), Map.entry("ko", "không"), Map.entry("k", "không"), Map.entry("hok", "không"), Map.entry("hông", "không"),
            Map.entry("khong", "không"), Map.entry("dc", "được"), Map.entry("đc", "được"), Map.entry("mk", "mình"), Map.entry("mik", "mình"),
            Map.entry("bn", "bao nhiêu"), Map.entry("nhiu", "nhiêu"), Map.entry("vs", "với"), Map.entry("j", "gì"), Map.entry("hnay", "hôm nay"),
            Map.entry("nhg", "những"), Map.entry("thg", "tháng"), Map.entry("ng", "người"), Map.entry("ngmai", "ngày mai"), Map.entry("trc", "trước"));
    public static final Pattern TOKEN = Pattern.compile("(?iuU)(?<![\\p{L}\\d/.])(?:" + String.join("|", WORDS.keySet()) + ")(?![\\p{L}\\d/])");
    /** Có số đứng ngay trước. */
    public static final Pattern AFTER_NUMBER = Pattern.compile("(?s).*\\d ?$");

    /** Chữ K viết hoa trong tên viết hoa, ví dụ CIRCLE K, không phải “không”. */
    public static final Pattern IN_CAPITAL_NAME = Pattern.compile("(?s).*\\p{Lu}{3,} $");

    private AbbreviationWords() {
    }
}
