package vn.botnhacviec.feature.dto;

import vn.botnhacviec.channel.OutgoingMessage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Việc một tính năng vừa làm và câu trả lời.
 *
 * @param action tên việc, trùng với cột cuối của bộ hội thoại trong corpus/features
 * @param fields chi tiết của việc, ví dụ item, time
 * @param image   ảnh PNG gửi kèm câu trả lời, null là không có
 * @param command khác null thì chuyển câu lệnh này cho bộ xử lý có sẵn thay vì trả lời
 */
public record FeatureResult(String action, Map<String, String> fields, OutgoingMessage reply, String command, byte[] image) {

    /** Bộ đoán đã đổi câu của người dùng thành câu chuẩn: đọc lại từ đầu như người dùng vừa nhắn câu đó. */
    public static final String GUESS_RUN = "GUESS_RUN";

    public static FeatureResult of(String action) {
        return new FeatureResult(action, new LinkedHashMap<>(), null, null, null);
    }

    /** Nhờ bộ xử lý có sẵn làm giúp bằng một câu lệnh chuẩn, ví dụ “chi đi chợ 250k”. */
    public static FeatureResult command(String text) {
        return new FeatureResult("COMMAND", new LinkedHashMap<>(), null, text, null);
    }

    /** Chưa làm gì, hỏi lại hoặc giải thích. */
    public static FeatureResult ask(String text) {
        return of("ASK").say(text);
    }

    /** Giữ nguyên câu trả lời, đổi tên việc. */
    public FeatureResult as(String other) {
        return new FeatureResult(other, fields, reply, command, image);
    }

    /** Ghi nhận việc này rồi nhờ bộ xử lý có sẵn làm bằng câu lệnh chuẩn. */
    public FeatureResult run(String text) {
        return new FeatureResult(action, fields, reply, text, image);
    }

    /** Gửi ảnh, câu trả lời thành chú thích của ảnh. */
    public FeatureResult picture(byte[] png) {
        return new FeatureResult(action, fields, reply, command, png);
    }

    public FeatureResult with(String name, Object value) {
        var copy = new LinkedHashMap<>(fields);
        if (value != null) copy.put(name, value.toString());
        return new FeatureResult(action, copy, reply, command, image);
    }

    public FeatureResult say(String text) {
        return new FeatureResult(action, fields, OutgoingMessage.of(text), command, image);
    }

    public FeatureResult say(String text, List<List<OutgoingMessage.Button>> buttons) {
        return new FeatureResult(action, fields, new OutgoingMessage(text, buttons), command, image);
    }

    public FeatureResult say(OutgoingMessage message) {
        return new FeatureResult(action, fields, message, command, image);
    }
}
