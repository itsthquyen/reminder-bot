package vn.botnhacviec.messagedraft.constants;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Giọng của tin. Loại tin nào thiếu mẫu cho giọng này thì dùng POLITE. */
public enum DraftTone {
    POLITE("lich su|le phep|lich thiep"),
    CLOSE("than mat|than thien|gan gui|suong sa"),
    SHORT("ngan gon|ngan|gon|khong sen|dung sen|bot sen|don gian"),
    FORMAL("trang trong|nghiem tuc|cong viec"),
    FUNNY("hai huoc|vui|di dom|hom hinh"),
    GENTLE("nhe nhang|kheo|mem|hoa khi|mat long|te nhi"),
    FIRM("dut khoat|cung ran|manh|thang than"),
    RESPECT("kinh trong|lon tuoi|nguoi gia"),
    POEM("co van|co dieu|tho"),
    ENGLISH("tieng anh|english");

    private final Pattern words;

    DraftTone(String words) {
        this.words = Pattern.compile(".*\\b(?:" + words + ")\\b.*");
    }

    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<DraftTone> in(String folded) {
        return Arrays.stream(values()).filter(t -> t.words.matcher(folded).matches()).findFirst();
    }
}
