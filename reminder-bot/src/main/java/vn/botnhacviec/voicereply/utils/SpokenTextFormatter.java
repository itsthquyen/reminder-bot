package vn.botnhacviec.voicereply.utils;

import vn.botnhacviec.voicereply.constants.NumberWords;
import vn.botnhacviec.voicereply.constants.VoiceConstants;
import vn.botnhacviec.voicereply.constants.VoiceMessages;

import java.util.regex.MatchResult;

import static vn.botnhacviec.voicereply.constants.VoicePatterns.*;

/** Đổi câu trả lời thành chữ dễ đọc thành tiếng: “50.000 đ” → “năm mươi nghìn đồng”, bỏ biểu tượng và link. */
public final class SpokenTextFormatter {

    private SpokenTextFormatter() {
    }

    public static String spoken(String text, boolean hideAmount, boolean shortOnly) {
        String s = URL.matcher(text).replaceAll(" ");
        s = MONEY.matcher(s).replaceAll(m -> hideAmount ? VoiceMessages.HIDDEN_AMOUNT
                : (m.group(1) == null ? "" : VoiceMessages.MINUS) + number(m.group(2)) + VoiceMessages.DONG);
        s = DATE.matcher(s).replaceAll(SpokenTextFormatter::date);
        s = TIME.matcher(s).replaceAll(m -> number(m.group(1)) + VoiceMessages.HOUR + (m.group(2).equals("00") ? "" : " " + number(m.group(2))));
        s = PERCENT.matcher(s).replaceAll(m -> number(m.group(1)) + (m.group(2) == null ? "" : NumberWords.POINT + number(m.group(2))) + VoiceMessages.PERCENT);
        s = DEGREE.matcher(s).replaceAll(m -> (m.group(1).startsWith("-") ? VoiceMessages.MINUS : "") + number(m.group(1).replace("-", ""))
                + VoiceMessages.DEGREE);
        s = GROUPED.matcher(s).replaceAll(m -> number(m.group()));
        s = NUMBER.matcher(s).replaceAll(m -> number(m.group()));
        s = SYMBOLS.matcher(s).replaceAll(" ");
        s = SPACES.matcher(LINE_END.matcher(s.strip()).replaceAll(". ").replace("..", ".")).replaceAll(" ").strip();
        return cut(s, shortOnly ? VoiceConstants.SHORT_LENGTH : VoiceConstants.MAX_LENGTH);
    }

    private static String number(String digits) {
        return VietnameseNumbers.words(Long.parseLong(digits.replace(".", "")));
    }

    private static String date(MatchResult m) {
        int day = Integer.parseInt(m.group(1));
        int month = Integer.parseInt(m.group(2));
        if (day < 1 || day > 31 || month < 1 || month > 12) return m.group();
        return VoiceMessages.DAY + number(m.group(1)) + VoiceMessages.MONTH + number(m.group(2));
    }

    /** Dừng ở cuối câu gần nhất. */
    private static String cut(String text, int max) {
        if (text.length() <= max) return text;
        var out = new StringBuilder();
        for (String sentence : SENTENCE_END.split(text)) {
            if (out.length() + sentence.length() + 1 > max) break;
            out.append(out.isEmpty() ? "" : " ").append(sentence);
        }
        return out.isEmpty() ? text.substring(0, max) : out.toString();
    }
}
