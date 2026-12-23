package vn.botnhacviec.medicine.constants;

import vn.botnhacviec.phraseguess.constants.PhraseIntent;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class MedicineConstants {

    public static final int LOW_STOCK_DAYS = 3;
    public static final int MAX_MEDICINES = 30;
    /** Trong bấy nhiêu giờ kể từ lúc nhắc, câu “uống rồi” vẫn tính cho liều đó. */
    public static final int ANSWER_HOURS = 4;
    public static final String DEFAULT_UNIT = "viên";
    public static final LocalTime MORNING = LocalTime.of(7, 0);
    public static final LocalTime NOON = LocalTime.of(12, 0);
    public static final LocalTime AFTERNOON = LocalTime.of(16, 0);
    public static final LocalTime EVENING = LocalTime.of(20, 0);
    /** Giờ uống mặc định khi chỉ nói “ngày N lần”. */
    public static final List<List<LocalTime>> TIMES_PER_DAY = List.of(List.of(LocalTime.of(8, 0)), List.of(LocalTime.of(8, 0), EVENING),
            List.of(MORNING, NOON, EVENING), List.of(MORNING, NOON, AFTERNOON, EVENING));
    public static final int NOON_FROM = 11;
    public static final int AFTERNOON_FROM = 14;
    public static final int EVENING_FROM = 18;

    public static final Map<String, String> PART_CODES = Map.of("sang", "morning", "trua", "noon", "chieu", "afternoon", "toi", "evening");
    public static final Map<String, String> PART_NAMES = Map.of("sang", "sáng", "trua", "trưa", "chieu", "chiều", "toi", "tối");
    public static final Map<String, String> PART_TITLES = Map.of("sang", "Buổi sáng", "trua", "Buổi trưa", "chieu", "Buổi chiều", "toi", "Buổi tối");
    /** Đơn vị đọc trên câu bỏ dấu, viết lại cho đủ dấu. */
    public static final Map<String, String> UNITS = Map.of("vien", "viên", "ml", "ml", "goi", "gói", "giot", "giọt", "muong", "muỗng", "ong", "ống", "nhat", "nhát", "lieu", "liều");

    /** Bộ đoán chắc là ý khác thì không tự thêm thuốc. */
    public static final List<String> CLOSE_INTENTS = List.of(PhraseIntent.MED_ADD.key(), PhraseIntent.MED_TAKEN.key(), PhraseIntent.MED_SKIP.key(), PhraseIntent.MED_QUERY.key(), PhraseIntent.REMIND_ADD.key(), PhraseIntent.REMIND_REPEAT.key());

    // bước ngữ cảnh
    public static final String DUE_STEP = "DUE";
    public static final String STOP_STEP = "STOP";
    public static final String CLEAR_STEP = "CLEAR";
    public static final String TAKEN_STEP = "TAKEN";

    private MedicineConstants() {
    }
}
