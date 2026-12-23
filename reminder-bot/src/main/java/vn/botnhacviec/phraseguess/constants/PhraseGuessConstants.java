package vn.botnhacviec.phraseguess.constants;

/** Ngưỡng tin cậy và nơi để mô hình. Ngưỡng chọn theo điểm đo trên câu thật, xem Documents/20. */
public final class PhraseGuessConstants {

    public static final String INTENT_MODEL = "/model/intents.bin.gz";
    public static final String SPAN_MODEL = "/model/spans.bin.gz";

    /** Từ đây trở lên thì câu chỉ xem được trả lời luôn. */
    public static final double SURE = 0.9;
    /** Từ đây trở lên mà trái ý quy tắc thì quy tắc không được tự ghi. */
    public static final double DOUBT = 0.7;
    /** Từ đây trở lên thì hỏi “ý bạn là…?”. */
    public static final double LIKELY = 0.5;
    /** Thiếu chi tiết nên chỉ đưa được câu mẫu: phải chắc hơn mức hỏi thường. */
    public static final double WORTH_HINTING = 0.7;
    /** Từ đây trở lên thì đưa vài lựa chọn. */
    public static final double POSSIBLE = 0.2;
    /** Lựa chọn phụ phải đạt ít nhất chừng này mới đáng đưa ra. */
    public static final double WORTH_SHOWING = 0.08;
    public static final int MAX_OPTIONS = 3;
    public static final int MAX_TEXT = 300;

    private PhraseGuessConstants() {
    }
}
