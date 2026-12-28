package vn.botnhacviec.messagedraft.constants;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Cách gọi người nhận, cách xưng, và vài cụm tiếng Anh cho mẫu cơ bản. */
public final class DraftWords {

    /** Người nhận nói theo vai → chữ dùng để gọi trong tin. */
    public static final Map<Pattern, String> CALLS = new LinkedHashMap<>();
    /** Người nhận → cách xưng mặc định. */
    public static final Map<Pattern, String> SELF = new LinkedHashMap<>();
    public static final Map<Pattern, String> REASONS_EN = new LinkedHashMap<>();
    public static final String BOSS = "sếp";
    public static final String DEFAULT_SELF = "mình";
    public static final String DEFAULT_CALL = "bạn";
    public static final String DEFAULT_CALL_EN = "Sir/Madam";
    public static final String EMOJI_WISH = " 🎉🎂";
    public static final String EMOJI_OTHER = " 😊";

    static {
        call("co giao|co chu nhiem|co", "cô");
        call("thay giao|thay", "thầy");
        call("khach hang|khach|doi tac|chu nha", "anh/chị");
        call("ban than|dong nghiep|dua ban|ban be|ban", "bạn");
        call("anh .*", "anh");
        call("chi .*", "chị");
        call("nguoi yeu", "người thương");
        self("sep|co.*|thay.*|khach.*|anh.*|chi.*|chu nha|doi tac|giam doc", "em");
        self("me|bo|ba|ma|ong|ngoai|noi", "con");
        reason("om|benh|sot", "I am not feeling well");
        reason("nha co viec", "I have a family matter");
        reason("dua con di kham", "I need to take my child to the doctor");
        reason("xe hong|hong xe", "my vehicle broke down");
        reason("ve que", "I need to go back to my hometown");
        reason("di cong tac", "I will be on a business trip");
        reason("dam cuoi ban|dam cuoi", "I will attend a wedding");
        reason("ket xe|tac duong", "of the traffic");
    }

    private static void call(String who, String word) {
        CALLS.put(Pattern.compile("^(?:" + who + ")$"), word);
    }

    private static void self(String who, String word) {
        SELF.put(Pattern.compile("^(?:" + who + ")$"), word);
    }

    private static void reason(String said, String english) {
        REASONS_EN.put(Pattern.compile("^(?:" + said + ")$"), english);
    }

    // Giọng của tin nhắn, ghi trong kết quả
    public static final String TONE_RESPECT = "kính trọng";
    public static final String TONE_NOT_CORNY = "không sến";
    public static final String TONE_KEEP_PEACE = "giữ hòa khí";

    private DraftWords() {
    }

    // Từ khóa so khớp trong câu người dùng, đã bỏ dấu và viết thường
    public static final String BA = "ba";
    public static final String CUOI = "cuoi";
    public static final String DAU = "dau";
    public static final String DAU_TIEN = "dau tien";
    public static final String HAI = "hai";
    public static final String NHAT = "nhat";
    public static final String SEN = "sen";
    public static final String SE_ = "se ";
}
