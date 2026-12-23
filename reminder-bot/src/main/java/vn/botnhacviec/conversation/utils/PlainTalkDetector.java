package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.constants.PlainTalkMessages;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.Optional;

import static vn.botnhacviec.conversation.constants.PlainTalkPatterns.*;

/** Nhận ra câu không phải để ghi: tin dán từ nơi khác, chuyện kể, con số không phải tiền. Hàm thuần, không đọc dữ liệu. */
public final class PlainTalkDetector {

    private PlainTalkDetector() {
    }

    /** Tin OTP hoặc quảng cáo dán vào chat: trả lời ngay, không cho các bộ ghi chép đọc. */
    public static Optional<String> replyToPastedNotice(String text) {
        String folded = ChatLanguage.fold(text);
        boolean hasCode = CODE_DIGITS.matcher(folded).matches();
        if (hasCode && (ONE_TIME_CODE_FOLDED.matcher(folded).matches()
                || VERIFICATION_NOTICE_FOLDED.matcher(folded).matches() && NOTICE_WORDS_FOLDED.matcher(folded).matches()))
            return Optional.of(PlainTalkMessages.ONE_TIME_CODE);
        if (ADVERTISEMENT_FOLDED.matcher(folded).matches()) return Optional.of(PlainTalkMessages.ADVERTISEMENT);
        return Optional.empty();
    }

    /** Che các con số có đơn vị đo, giữ nguyên độ dài để vị trí chữ không đổi. */
    public static String maskMeasuredNumbers(String folded) {
        String masked = MEASURED_NUMBER_FOLDED.matcher(folded).replaceAll(match -> " ".repeat(match.group().length()));
        var words = WORD_COUNT_FOLDED.matcher(masked);
        if (!words.find()) return masked;
        return masked.substring(0, words.start(1)) + " ".repeat(words.group(1).length()) + masked.substring(words.end(1));
    }

    /** Có số tiền nhưng không phải tiền của người dùng: doanh thu phim, điều ước, câu hỏi, mã số. */
    public static boolean mentionsMoneyOnly(String folded) {
        return NOT_MY_MONEY_FOLDED.matcher(folded).matches() || NUMBER_IS_A_CODE_FOLDED.matcher(folded).matches();
    }

    public static boolean isSavedMoney(String folded) {
        return SAVED_MONEY_FOLDED.matcher(folded).matches();
    }

    /** “Tôi là một bác sĩ”, “nói chung là mệt”: có chữ “là” nhưng không phải thông tin cần nhớ. */
    public static boolean isStory(String text) {
        String lower = TextNormalizer.lower(TextNormalizer.nfc(text)).strip();
        String folded = ChatLanguage.fold(text);
        return STORY_SUBJECT.matcher(lower).matches() || STORY_VERB_BEFORE_IS.matcher(lower).matches()
                || STORY_AFTER_IS.matcher(lower).matches() || DEADLINE_STATEMENT_FOLDED.matcher(folded).matches()
                || LEAVE_IT_THERE_FOLDED.matcher(folded).matches() || LONG_TALK.matcher(folded).matches();
    }

    public static boolean dependsOnWeather(String text) {
        String lower = TextNormalizer.lower(TextNormalizer.nfc(text));
        return WEATHER_CONDITION.matcher(lower).matches()
                || lower.equals(TextNormalizer.fold(lower)) && WEATHER_CONDITION_FOLDED.matcher(lower).matches();
    }
}
