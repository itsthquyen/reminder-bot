package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.TalkWordsPatterns;

import java.util.Arrays;

/** Lời đưa đẩy khi trò chuyện. Chúng không bao giờ là tên một món đồ, một ghi chú hay một việc cần nhắc. */
public final class TalkWords {

    private TalkWords() {
    }

    /** Cả cụm chỉ gồm lời đưa đẩy: “nhầm”, “thật tình là bây giờ”. */
    public static boolean only(String text) {
        return TalkWordsPatterns.ONLY_TALK.matcher(TextNormalizer.lower(text.strip())).matches();
    }

    /** “Nói ngắn gọn là thôi kệ”: chữ “là” chỉ đưa đẩy, câu không khai báo điều gì để lưu. */
    public static boolean emptyStatement(String text) {
        var statement = TalkWordsPatterns.STATEMENT.matcher(TextNormalizer.lower(text));
        return statement.matches() && only(statement.group(1));
    }

    /** Có số tiền mà không nêu mua gì, trong khi nói khá dài: chưa rõ là khoản mới hay lời sửa. */
    public static boolean namesNoPurchase(String withoutAmount) {
        return TalkWordsPatterns.ONLY_AROUND_MONEY.matcher(TextNormalizer.lower(withoutAmount).strip().replaceAll("\\s+", " ")).matches();
    }

    /** Nội dung lời nhắc không nêu việc gì: “thì”, “tới hãy”, “mà này, nhắc lại mình”. */
    public static boolean namesNoTask(String content) {
        String said = TextNormalizer.lower(content.strip());
        return TalkWordsPatterns.ONLY_ASKING.matcher(said).matches()
                || Arrays.stream(said.split(",")).map(String::strip).anyMatch(part -> TalkWordsPatterns.REMIND_AGAIN.matcher(part).matches());
    }
}
