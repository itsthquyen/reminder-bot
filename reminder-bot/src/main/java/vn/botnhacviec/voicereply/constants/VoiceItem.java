package vn.botnhacviec.voicereply.constants;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

/** Thứ có thể nhờ đọc và câu lệnh lấy nội dung. */
public enum VoiceItem {
    AGENDA("(?:lich|viec|lich trinh)(?: (?:hom nay|cua minh))*|(?:may )?viec con lai(?: hom nay)?", "lịch hôm nay"),
    BRIEFING("ban tin(?: sang| hom nay)?", "bản tin"),
    SPENDING("chi tieu(?: hom nay)?|thu chi(?: hom nay)?", "hôm nay chi bao nhiêu"),
    WEATHER("thoi tiet(?: hom nay)?", "thời tiết"),
    NEWS("tin tuc|tin moi|bao", "tin tức"),
    SHOPPING("danh sach (?:di cho|mua do|mua sam)", null);

    private final Pattern words;
    private final String command;

    VoiceItem(String words, String command) {
        this.words = Pattern.compile("^(?:" + words + ")$");
        this.command = command;
    }

    /** Null khi nội dung lấy thẳng từ danh sách đi chợ. */
    public String command() {
        return command;
    }

    public static Optional<VoiceItem> of(String folded) {
        return Arrays.stream(values()).filter(i -> i.words.matcher(folded).matches()).findFirst();
    }
}
