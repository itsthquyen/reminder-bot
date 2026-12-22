package vn.botnhacviec.feature.dto;

import vn.botnhacviec.feature.utils.Abbreviations;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

/**
 * Một câu người dùng nhắn, đã chuẩn hóa để các tính năng đọc.
 *
 * @param text     câu gốc, bỏ khoảng trắng thừa, dấu chấm cuối và từ đệm đầu cuối
 * @param folded   như trên nhưng chữ thường, bỏ dấu
 * @param question có dấu hỏi ở cuối
 */
public record FeatureMessage(UserContext context, String raw, String text, String folded, boolean question, LocalDateTime now) {

    private static final Pattern LEADING = Pattern.compile("(?iuU)^(?:(?:ê|ờ|ờm|ừm|ừ|à|này|ơ|bot ơi|bot oi|ad ơi|à mà|nè|um|uh|oi|a(?= [a-z ,]*$)|e(?= [a-z ,]*$)|nay(?= [a-z ,]*$)|o(?= [a-z ,]*$))[, ]+)+");
    private static final Pattern TRAILING = Pattern.compile(
            "(?iuU)(?:[, ]+(?:nhé|nhe|nha|nhá|nghen|hen|nghe bot|nghe|ạ|nhỉ|nhi|giùm cái|gium cai|giúp mình|giup minh|giùm mình|gium minh|giùm|gium|giúp|giup|với|voi|bot ơi|đi bot|di bot|ta))+$");

    public static FeatureMessage of(UserContext context, String raw, LocalDateTime now) {
        String text = TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ");
        boolean question = text.endsWith("?");
        text = LEADING.matcher(Abbreviations.expand(text.replaceFirst("[.!?…]+$", ""))).replaceFirst("");
        String shorter = TRAILING.matcher(text).replaceFirst("").strip();
        if (!shorter.isEmpty()) text = shorter;
        return new FeatureMessage(context, raw, text, ChatLanguage.fold(text), question, now);
    }

    public long userId() {
        return context.user().getId();
    }

    public long accountId() {
        return context.account().getId();
    }

    public LocalDate today() {
        return now.toLocalDate();
    }

    public String lower() {
        return TextNormalizer.lower(text);
    }

    /** Phần của câu gốc ứng với một nhóm đã khớp trên câu bỏ dấu. Hai câu luôn dài bằng nhau. */
    public String original(java.util.regex.Matcher match, int group) {
        return match.group(group) == null ? null : text.substring(match.start(group), match.end(group)).strip();
    }
}
