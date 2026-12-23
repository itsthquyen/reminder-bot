package vn.botnhacviec.teamfund.utils;

import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.teamfund.constants.FundPatterns;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

/** Tách “Lan, Nam với Huy” thành từng tên và loại những chữ không phải tên người. */
public final class FundNames {

    private FundNames() {
    }

    public static List<String> split(String names) {
        var out = new ArrayList<String>();
        // Câu bỏ dấu dài bằng câu gốc nên cắt theo cùng vị trí
        Matcher separator = FundPatterns.SEPARATOR.matcher(ChatLanguage.fold(names));
        int from = 0;
        while (separator.find()) {
            add(out, names.substring(from, separator.start()));
            from = separator.end();
        }
        add(out, names.substring(from));
        return out;
    }

    private static void add(List<String> out, String name) {
        if (!name.isBlank()) out.add(name.strip());
    }

    public static boolean person(String name) {
        return PersonNames.person(name);
    }
}
