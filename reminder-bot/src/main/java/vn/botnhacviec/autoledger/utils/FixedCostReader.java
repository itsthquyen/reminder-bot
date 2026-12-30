package vn.botnhacviec.autoledger.utils;

import vn.botnhacviec.autoledger.constants.FixedCostConstants;
import vn.botnhacviec.autoledger.dto.FixedWish;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.feature.constants.MoneyWordPatterns;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationPatterns;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.botnhacviec.autoledger.constants.FixedCostPatterns.*;

/** Đọc “tiền nhà 3tr ngày 5 hằng tháng tự ghi” thành tên, số tiền và ngày. */
public final class FixedCostReader {

    private static final Pattern AMOUNT = Pattern.compile(MoneyWordPatterns.AMOUNT);
    /** Dấu câu, nên cuối cùng sẽ được dọn cùng các dấu câu khác. */
    private static final char FILLER = ';';

    private FixedCostReader() {
    }

    /** Rỗng khi câu không phải khoản trả đều hằng tháng, hoặc thiếu số tiền. Thiếu ngày thì chỉ nhận khi đã xin tự ghi, để hỏi thêm ngày. */
    public static Optional<FixedWish> read(FeatureMessage message) {
        String said = message.folded();
        boolean auto = AUTO.matcher(said).find();
        if (message.question() || !MONTHLY.matcher(said).find()) return Optional.empty();
        if (!auto && (REMIND.matcher(said).find() || alreadyABill(said))) return Optional.empty();
        int day = day(said);
        String rest = blank(blank(blank(blank(message.text(), MONTHLY), EDGE_OF_MONTH), DAY), AUTO);
        if (day == 0 && !auto || somethingElse(rest)) return Optional.empty();
        var amount = MoneyWordsReader.first(rest);
        if (amount.isEmpty() || amount.getAsLong() < FixedCostConstants.MIN_AMOUNT || amount.getAsLong() > MoneyLimits.MAX_AMOUNT) return Optional.empty();
        String title = title(rest);
        return title == null ? Optional.empty() : Optional.of(new FixedWish(title, amount.getAsLong(), day, auto));
    }

    /** Câu xin tự ghi một khoản tiền vào, là việc bot chưa làm được. */
    public static boolean income(FeatureMessage message) {
        String said = message.folded();
        return AUTO.matcher(said).find() && MONTHLY.matcher(said).find() && INCOME.matcher(said).find() && MoneyWordsReader.first(message.text()).isPresent();
    }

    private static boolean somethingElse(String rest) {
        String folded = ChatLanguage.fold(rest);
        boolean plain = folded.equals(TextNormalizer.lower(rest));
        return plain ? NOT_COST_PLAIN.matcher(folded).find() : NOT_COST.matcher(rest).find();
    }

    /** Tên để so sánh: “nộp tiền mạng” và “tiền mạng” là một. */
    public static String bare(String title) {
        String folded = ChatLanguage.fold(title).strip();
        Matcher lead = LEAD.matcher(folded);
        return lead.find() ? folded.substring(lead.end()) : folded;
    }

    /** “mỗi tháng ngày 15 đóng tiền mạng 250k” đã có phần hóa đơn lo từ trước. */
    private static boolean alreadyABill(String said) {
        return PersonalItemConversationPatterns.MOI_THANG_NGAY_TOI.matcher(said).matches()
                || PersonalItemConversationPatterns.THEM_HOA_DON_MOI.matcher(said).matches();
    }

    /** Câu trả lời cho “ngày mấy hằng tháng”: “5”, “ngày 5”, “mùng 5”, “cuối tháng”. 0 khi không phải một ngày. */
    public static int answeredDay(String said) {
        Matcher bare = BARE_DAY.matcher(said);
        if (bare.matches()) return day(DAY_WORD + bare.group(1));
        return said.split(" ").length <= FixedCostConstants.MAX_DAY_WORDS ? day(said) : 0;
    }

    /** 0 khi câu không nói ngày nào trong tháng. */
    private static int day(String said) {
        Matcher day = DAY.matcher(said);
        if (day.find()) {
            int number = Integer.parseInt(day.group(1));
            return number > FixedCostConstants.LAST_DAY || number < 1 ? 0 : number;
        }
        Matcher edge = EDGE_OF_MONTH.matcher(said);
        if (!edge.find()) return 0;
        return edge.group(1).equals(FIRST) ? 1 : FixedCostConstants.LAST_DAY;
    }

    /** Che phần đã đọc. Câu gốc và câu bỏ dấu dài bằng nhau nên vị trí dùng chung được, miễn là không có khoảng trắng ở hai đầu. */
    private static String blank(String text, Pattern pattern) {
        var out = new StringBuilder(text);
        for (Matcher found = pattern.matcher(ChatLanguage.fold(text)); found.find(); )
            for (int i = found.start(); i < found.end(); i++) out.setCharAt(i, FILLER);
        return out.toString();
    }

    /** Null khi có nhiều số tiền, hoặc phần còn lại không phải một cái tên. */
    private static String title(String rest) {
        var out = new StringBuilder(rest);
        int amounts = 0;
        for (Matcher found = AMOUNT.matcher(ChatLanguage.fold(rest)); found.find(); ) {
            if (MoneyWordsReader.first(rest.substring(found.start(), found.end())).isEmpty()) continue;
            amounts++;
            for (int i = found.start(); i < found.end(); i++) out.setCharAt(i, FILLER);
        }
        String name = SPACES.matcher(PUNCTUATION.matcher(out).replaceAll(" ")).replaceAll(" ").strip();
        Matcher lead = LEAD.matcher(ChatLanguage.fold(name));
        if (lead.find()) name = name.substring(lead.end());
        name = TAIL.matcher(name).replaceFirst("").strip();
        boolean named = name.length() >= FixedCostConstants.MIN_TITLE && name.length() <= FixedCostConstants.MAX_TITLE && HAS_WORD.matcher(name).matches();
        return amounts == 1 && named ? Character.toUpperCase(name.charAt(0)) + name.substring(1) : null;
    }
}
