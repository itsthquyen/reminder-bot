package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ChoicePromptService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ChoicePromptPatterns {

    // unsure
    public static final Pattern UNSURE_PATTERN_2 = Pattern.compile("(?sU).*\\p{L}{2,}.*");

    // choices
    public static final Pattern CHOICES_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern CHOICES_PATTERN_2 = Pattern.compile(EverydayTextPatterns.AMT);
    public static final Pattern ANH_CHI_EM_CO = Pattern.compile("(?U)(?:(?:anh|chị|em|cô|chú|bác|bạn) )?\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)?");
    public static final Pattern CHOICES_PATTERN_3 = Pattern.compile("^(.+) (\\d{1,3})$");

    // propose
    public static final Pattern RIENG_THI_LA_BAY = 
            Pattern.compile("(?:rieng|thi|la|bay gio|gio|luc|vao|co|cai|do|nay|kia|lich|hen|nhe|di|toi|den|ve|mai|ma|hom|roi|a|\\s)+");
    public static final Pattern HOM_QUA_KIA_DA = 
            Pattern.compile("(?U).*\\b(?:hôm qua|hôm kia|hom qua|đã|vừa|rồi|roi|không|khong|chưa|chua|đừng|nếu|giả sử)\\b.*");
    public static final Pattern NHAC_TOI_MINH_TUI = Pattern.compile(EverydayTextPatterns.F + "^(?:nhắc|nhac)(?: (?:tôi|mình|tui|toi|minh))? ");

    private ChoicePromptPatterns() {
    }
}
