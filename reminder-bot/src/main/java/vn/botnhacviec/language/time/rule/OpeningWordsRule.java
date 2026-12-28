package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.TimeParserWords;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.List;
import java.util.regex.Matcher;

/** Bỏ qua "nhắc tôi", "nhớ giùm mình"… ở đầu câu, để "tôi" không bị hiểu thành "tối". */
public final class OpeningWordsRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        Matcher word = VietnameseTimeParserPatterns.WORD.matcher(sentence.folded);
        int end = 0;
        while (word.find(end) && word.start() == end && isOpening(sentence, word, end == 0)) {
            end = word.end();
        }
        if (end > 0) {
            sentence.use(0, end);
        }
    }

    private static boolean isOpening(Sentence sentence, Matcher word, boolean first) {
        List<String> forms = (first ? TimeParserWords.PREFIX_FIRST : TimeParserWords.PREFIX_NEXT).get(word.group(1));
        return forms != null && (!sentence.accented || forms.contains(sentence.lower.substring(word.start(1), word.end(1))));
    }
}
