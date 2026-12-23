package vn.botnhacviec.flashcard.constants;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Tự chấm sau khi nhớ lại một thẻ. */
public enum ReviewGrade {
    AGAIN("Quên", "(?:minh )?(?:quen|khong nho|khong biet|sai|chiu|ko nho|ko biet)(?: roi| mat roi| mat)?"),
    HARD("Khó", "(?:hoi )?kho(?: qua| nho| nhi| the)?|mai moi nho"),
    GOOD("Nhớ", "(?:minh )?(?:nho|biet|thuoc|dung)(?: roi| chu)?"),
    EASY("Dễ", "(?:qua )?de(?: ot| qua| the| lam| ec)?");

    private final String label;
    private final Pattern words;

    ReviewGrade(String label, String words) {
        this.label = label;
        this.words = Pattern.compile("^(?:" + words + ")$");
    }

    public String label() { return label; }

    public String code() { return name().toLowerCase(Locale.ROOT); }

    public static Optional<ReviewGrade> of(String folded) {
        return Arrays.stream(values()).filter(g -> g.words.matcher(folded).matches()).findFirst();
    }
}
