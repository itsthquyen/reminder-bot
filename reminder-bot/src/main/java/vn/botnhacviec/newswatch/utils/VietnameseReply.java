package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.VietnameseText;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Đọc hai dòng AI viết và bỏ phần không tin được. */
public final class VietnameseReply {

    private VietnameseReply() {
    }

    /** original là tiêu đề và đoạn giới thiệu gốc. Rỗng khi tiêu đề không dùng được; riêng tóm tắt hỏng thì chỉ bỏ tóm tắt. */
    public static Optional<VietnameseText> read(String answer, String original) {
        List<String> lines = answer.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
        if (lines.isEmpty() || lines.size() > 2) return Optional.empty();
        String title = NewsWordPatterns.LINE_MARK.matcher(lines.getFirst()).replaceFirst("");
        if (title.isEmpty() || title.length() > NewsWatchConstants.MAX_TITLE_VI || title.startsWith(NewsWatchMessages.NO_SUMMARY)
                || !numbersKnown(title, original)) return Optional.empty();
        String summary = lines.size() < 2 ? "" : NewsWordPatterns.LINE_MARK.matcher(lines.getLast()).replaceFirst("");
        int length = summary.length();
        boolean usable = length >= NewsWatchConstants.MIN_SUMMARY && length <= NewsWatchConstants.MAX_SUMMARY;
        return Optional.of(new VietnameseText(title, usable && numbersKnown(summary, original) ? summary : null));
    }

    /** Con số nào không có trong bài gốc thì không tin được. */
    static boolean numbersKnown(String written, String original) {
        return numbers(original).containsAll(numbers(written));
    }

    /** Bỏ dấu phân cách để “1,5” và “1.5” là một. */
    private static Set<String> numbers(String text) {
        Set<String> out = new HashSet<>();
        var match = NewsWordPatterns.NUMBER.matcher(text);
        while (match.find()) out.add(NewsWordPatterns.SEPARATOR.matcher(match.group()).replaceAll(""));
        return out;
    }
}
