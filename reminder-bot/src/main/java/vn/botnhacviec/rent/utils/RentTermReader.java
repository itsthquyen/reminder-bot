package vn.botnhacviec.rent.utils;

import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.constants.RentField;
import vn.botnhacviec.rent.constants.RentPatterns;
import vn.botnhacviec.rent.constants.RentWords;
import vn.botnhacviec.rent.dto.RentTerm;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

/** Đọc các điều khoản như “điện 3.500, nước 100k một người, 3 người”. */
public final class RentTermReader {

    /** Chữ thế chỗ phần đã đọc, để không đọc lại lần hai. */
    private static final char READ = ' ';

    /**
     * @param complete cả câu chỉ gồm điều khoản, không còn chữ nào khác
     */
    public record Terms(List<RentTerm> all, boolean complete) {
    }

    private RentTermReader() {
    }

    /** 3.500 là ba nghìn rưỡi, 3k8 là ba nghìn tám, 1.250 là một nghìn hai trăm năm mươi. */
    public static long value(String said) {
        Matcher thousands = RentPatterns.THOUSAND_AND.matcher(said);
        if (thousands.matches()) return Long.parseLong(thousands.group(1)) * 1000 + Long.parseLong(thousands.group(2)) * 100;
        var money = MoneyWordsReader.only(said);
        if (money.isPresent()) return money.getAsLong();
        String digits = said.replaceAll("\\D", "");
        return digits.isEmpty() || digits.length() > 12 ? 0 : Long.parseLong(digits);
    }

    private static boolean plainNumber(String said) {
        return said.chars().noneMatch(Character::isLetter);
    }

    /**
     * @param priceKnown  phòng đã có giá điện, nên “điện 1.250” dễ là số công tơ
     * @param lastReading số công tơ gần nhất, null nếu chưa có
     */
    public static Terms read(String folded, boolean priceKnown, Integer lastReading) {
        var terms = new ArrayList<RentTerm>();
        var rest = new StringBuilder(folded);
        for (var pattern : RentPatterns.TERMS.entrySet()) {
            Matcher m = pattern.getKey().matcher(rest);
            if (!m.find()) continue;
            boolean first = pattern.getValue() == RentField.OLD_ELECTRIC && !m.group().contains(RentWords.THANG_TRUOC);
            terms.add(new RentTerm(pattern.getValue(), value(m.group(1)), first));
            erase(rest, m);
        }
        plain(rest, terms, priceKnown, lastReading);
        boolean complete = RentPatterns.CONNECTIVES.matcher(rest).replaceAll("").isEmpty();
        return new Terms(terms.stream().filter(RentTermReader::plausible).toList(), complete && terms.stream().allMatch(RentTermReader::plausible));
    }

    private static void erase(StringBuilder text, Matcher found) {
        int from = found.start();
        int to = found.end();
        for (int i = from; i < to; i++) text.setCharAt(i, READ);
    }

    /** “Điện 1.250, nước 45” là số công tơ; “điện 3.500, nước 100k” là giá. */
    private static void plain(StringBuilder rest, List<RentTerm> terms, boolean priceKnown, Integer lastReading) {
        Matcher electric = RentPatterns.PLAIN_ELECTRIC.matcher(rest);
        String power = electric.find() ? electric.group(1) : null;
        if (power != null) erase(rest, electric);
        Matcher water = RentPatterns.PLAIN_WATER.matcher(rest);
        String flow = water.find() ? water.group(1) : null;
        if (flow != null) erase(rest, water);
        boolean meters = flow != null && plainNumber(flow) && value(flow) < RentConstants.ROUND_TO;
        if (flow != null) terms.add(new RentTerm(meters ? RentField.WATER : value(flow) >= RentConstants.WATER_PER_PERSON_FROM
                ? RentField.WATER_PER_PERSON : RentField.WATER_PRICE, value(flow), false));
        if (power == null) return;
        boolean above = priceKnown && lastReading != null && value(power) >= lastReading;
        terms.add(new RentTerm(plainNumber(power) && (meters || flow == null && above) ? RentField.ELECTRIC : RentField.ELECTRIC_PRICE, value(power), false));
    }

    private static boolean plausible(RentTerm term) {
        long v = term.value();
        return switch (term.field()) {
            case ELECTRIC_PRICE -> v >= RentConstants.MIN_ELECTRIC_PRICE && v <= RentConstants.MAX_ELECTRIC_PRICE;
            case PEOPLE -> v >= 1 && v <= RentConstants.MAX_PEOPLE;
            case DUE_DAY -> v >= 1 && v <= 31;
            case ELECTRIC, WATER, OLD_ELECTRIC, OLD_WATER -> v <= RentConstants.MAX_READING;
            default -> v > 0 && v <= RentConstants.MAX_RENT;
        };
    }
}
