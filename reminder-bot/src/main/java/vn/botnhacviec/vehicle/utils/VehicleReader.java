package vn.botnhacviec.vehicle.utils;

import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.botnhacviec.vehicle.constants.VehiclePatterns.*;

/** Lấy tên xe, việc và số km trong câu. */
public final class VehicleReader {

    private VehicleReader() {
    }

    public static Optional<String> service(String text) {
        return first(SERVICE, text, 1);
    }

    public static Optional<String> paper(String text) {
        return first(PAPER, text, 1);
    }

    /** “đăng ký xe” có chữ xe nhưng không phải tên xe, nên bỏ tên việc ra trước. */
    public static Optional<String> name(String text) {
        return first(NAME, without(PAPER, without(SERVICE, text)), 1);
    }

    public static Optional<Integer> km(String text) {
        Matcher exact = KM_EXACT.matcher(ChatLanguage.fold(text));
        if (exact.find()) return Optional.of(number(exact.group(1)));
        Matcher m = KM_AMOUNT.matcher(ChatLanguage.fold(text));
        return m.find() ? Optional.of(number(m.group(1))) : Optional.empty();
    }

    /** 12.000, 21k, 30 nghìn */
    public static int number(String said) {
        String digits = said.replaceAll("\\D", "");
        int n = Integer.parseInt(digits);
        return THOUSANDS.matcher(said).matches() ? n * 1000 : n;
    }

    private static Optional<String> first(Pattern pattern, String text, int group) {
        Matcher m = pattern.matcher(ChatLanguage.fold(text));
        String t = text.strip();
        return m.find() ? Optional.of(t.substring(m.start(group), m.end(group))) : Optional.empty();
    }

    private static String without(Pattern pattern, String text) {
        Matcher m = pattern.matcher(ChatLanguage.fold(text));
        String t = text.strip();
        return m.find() ? t.substring(0, m.start()) + " , " + t.substring(m.end()) : t;
    }
}
