package vn.botnhacviec.phraseguess.constants;

/** Ngưỡng tin cậy và nơi để mô hình. Ngưỡng chọn theo điểm đo trên câu thật, xem Documents/20. */
public final class PhraseGuessConstants {

    public static final String INTENT_MODEL = "/model/intents.bin.gz";
    public static final String SPAN_MODEL = "/model/spans.bin.gz";

    public static final String FEATURE_MODELS = "/model/feature-actions.bin.gz";
    /** Bộ đoán câu nói tiếp, nhìn cả hoàn cảnh. */
    public static final String CONTEXT_MODEL = "/model/context-acts.bin.gz";
    /** Mỗi dòng: mẩu hoàn cảnh, các việc có thể xảy ra trong đó. */
    public static final String CONTEXT_ALLOWED = "/model/context-allowed.tsv";
    public static final String CONTEXT_SPAN_MODEL = "/model/context-spans.bin.gz";
    /** Mỗi dòng: tính năng, việc, câu chuẩn. */
    public static final String FEATURE_COMMANDS = "/model/feature-commands.tsv";
    /** Câu của việc khác, tính năng đang nói dở không nên nhận. */
    public static final String OTHER = "other";
    /** Đang nói dở một món mà bộ đoán của món đó đạt mức này thì hỏi lại trong món đó. */
    public static final double IN_FEATURE = 0.3;
    /** Bộ đoán chung chắc từ mức này là việc khác thì để việc khác lo. */
    public static final double CLEARLY_ELSEWHERE = 0.8;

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
