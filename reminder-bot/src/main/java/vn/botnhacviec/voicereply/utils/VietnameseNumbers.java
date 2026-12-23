package vn.botnhacviec.voicereply.utils;

import vn.botnhacviec.voicereply.constants.NumberWords;

import java.util.ArrayList;
import java.util.List;

/** 1.250.000 → “một triệu hai trăm năm mươi nghìn”. */
public final class VietnameseNumbers {

    private static final int GROUP = 1000;

    private VietnameseNumbers() {
    }

    public static String words(long number) {
        if (number == 0) return NumberWords.DIGITS[0];
        var groups = new ArrayList<Integer>();
        for (long n = number; n > 0; n /= GROUP) groups.add((int) (n % GROUP));
        var out = new ArrayList<String>();
        for (int i = groups.size() - 1; i >= 0; i--) {
            int value = groups.get(i);
            if (value == 0) {
                // 1.000.000.000.000 đọc là một nghìn tỷ
                if (i == 3 && !out.isEmpty()) out.add(NumberWords.UNITS[3]);
                continue;
            }
            out.addAll(group(value, i < groups.size() - 1));
            String unit = i < NumberWords.UNITS.length ? NumberWords.UNITS[i] : NumberWords.UNITS[1] + " " + NumberWords.UNITS[3];
            if (!unit.isEmpty()) out.add(unit);
        }
        return String.join(" ", out);
    }

    /** full: nhóm nằm sau nhóm khác nên phải đọc đủ “không trăm linh năm”. */
    private static List<String> group(int n, boolean full) {
        int hundreds = n / 100;
        int tens = n / 10 % 10;
        int ones = n % 10;
        var out = new ArrayList<String>();
        if (hundreds > 0 || full) {
            out.add(NumberWords.DIGITS[hundreds]);
            out.add(NumberWords.HUNDRED);
        }
        if (tens == 0) {
            if (ones > 0 && !out.isEmpty()) out.add(NumberWords.ZERO_TENS);
        } else if (tens == 1) out.add(NumberWords.TEN);
        else {
            out.add(NumberWords.DIGITS[tens]);
            out.add(NumberWords.TENS);
        }
        if (ones == 1 && tens > 1) out.add(NumberWords.ONE_AFTER_TENS);
        else if (ones == 5 && tens > 0) out.add(NumberWords.FIVE_AFTER_TENS);
        else if (ones > 0) out.add(NumberWords.DIGITS[ones]);
        return out;
    }
}
