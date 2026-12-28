package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.DayPeriod;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.regex.MatchResult;

/** "hôm nay", "mai", "ngày kia", "mốt", "tối nay". */
public final class DayWordRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (!draft.needsDate()) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.DAY_WORD, x -> isDay(sentence, x));
        if (m == null) return;
        draft.date = switch (word(m)) {
            case "hom nay", "bua nay", "nay" -> draft.today;
            case "ngay mai", "mai" -> draft.today.plusDays(1);
            default -> draft.today.plusDays(2); // ngày kia, mốt
        };
        if (m.group(1) != null) {
            draft.period = DayPeriod.of(m.group(1));
        }
        sentence.use(m);
    }

    private static boolean isDay(Sentence sentence, MatchResult x) {
        // "gọi cho Mai": tên người
        if (word(x).equals("mai") && sentence.original.startsWith("Mai", x.start(2))
                && VietnameseTimeParserPatterns.GOI_CHO_GAP_CHI.matcher(sentence.folded.substring(0, x.start(2))).matches()) return false;
        if (x.group(1) != null && !sentence.accentOk(x, 1)) return false;
        return switch (word(x)) {
            case "nay" -> x.group(1) != null;
            case "mot" -> sentence.accented ? sentence.accentOk(x, 2) : x.group(1) != null;
            default -> true;
        };
    }

    private static String word(MatchResult m) {
        return m.group(2).replaceAll("\\s+", " ");
    }
}
