package vn.botnhacviec.teampoll.utils;

import vn.botnhacviec.feature.constants.WhenPatterns;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.teampoll.constants.PollConstants;
import vn.botnhacviec.teampoll.constants.PollMessages;
import vn.botnhacviec.teampoll.constants.PollPatterns;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

/** Đọc câu hỏi và các lựa chọn từ lời tạo bình chọn. */
public final class PollReader {

    public record Draft(String question, List<String> options) {
    }

    private PollReader() {
    }

    public static Optional<Draft> read(GroupMessage message) {
        Matcher start = PollPatterns.START.matcher(message.folded());
        if (!start.matches()) return Optional.empty();
        String rest = message.original(start, 1);
        int colon = rest.indexOf(':');
        String question = colon < 0 ? "" : withoutLead(rest.substring(0, colon));
        var options = options(withoutLead(colon < 0 ? rest : rest.substring(colon + 1)));
        if (options.size() < PollConstants.MIN_OPTIONS) return Optional.empty();
        String tail = question.isEmpty() ? sharedTail(options) : "";
        String title = !question.isEmpty() ? question : tail.isEmpty() ? PollMessages.DEFAULT_QUESTION : tail;
        return Optional.of(new Draft(Character.toUpperCase(title.charAt(0)) + cut(title.substring(1), PollConstants.MAX_QUESTION), options));
    }

    private static String withoutLead(String text) {
        Matcher lead = PollPatterns.LEAD.matcher(ChatLanguage.fold(text));
        return lead.find() ? text.substring(lead.end()).strip() : text.strip();
    }

    private static List<String> options(String text) {
        var options = new ArrayList<String>();
        Matcher or = PollPatterns.OR.matcher(ChatLanguage.fold(text));
        int from = 0;
        while (or.find()) {
            add(options, text.substring(from, or.start()));
            from = or.end();
        }
        add(options, text.substring(from));
        return options;
    }

    private static void add(List<String> options, String text) {
        String title = cut(PollPatterns.NUMBERED.matcher(text.strip()).replaceFirst("").strip(), PollConstants.MAX_TITLE);
        boolean known = options.stream().anyMatch(o -> ChatLanguage.fold(o).equals(ChatLanguage.fold(title)));
        if (!title.isEmpty() && !known) options.add(title);
    }

    /** “Thứ 7 hay chủ nhật đi ăn”: phần sau ngày ở lựa chọn cuối là câu hỏi chung. */
    private static String sharedTail(List<String> options) {
        String last = options.getLast();
        Matcher day = WhenPatterns.DATE.matcher(ChatLanguage.fold(last));
        boolean allDays = options.stream().allMatch(o -> WhenPatterns.DATE.matcher(ChatLanguage.fold(o)).find());
        if (!allDays || !day.find() || day.start() > 0 || day.end() == last.length()) return "";
        options.set(options.size() - 1, last.substring(0, day.end()));
        return last.substring(day.end()).strip();
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }
}
