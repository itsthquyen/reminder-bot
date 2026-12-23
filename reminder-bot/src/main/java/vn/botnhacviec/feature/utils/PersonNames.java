package vn.botnhacviec.feature.utils;

import vn.botnhacviec.feature.constants.PersonNamePatterns;
import vn.botnhacviec.language.utils.ChatLanguage;

/** Phân biệt tên người với từ thường: “Minh” là tên, “mình” thì không; “Tuấn” là tên, “tuần” thì không. */
public final class PersonNames {

    private PersonNames() {
    }

    /** name là chữ gốc, còn dấu và chữ hoa. */
    public static boolean person(String name) {
        String folded = ChatLanguage.fold(name);
        if (name.isBlank() || folded.split(" ").length > PersonNamePatterns.MAX_WORDS) return false;
        if (PersonNamePatterns.NEVER.matcher(folded).matches() || PersonNamePatterns.ACCENTED.matcher(name).matches()) return false;
        boolean plain = name.equals(folded);
        return !plain || !PersonNamePatterns.UNACCENTED.matcher(folded).matches();
    }
}
