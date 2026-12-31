package vn.botnhacviec.aihelp.dto;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Điều bot đoán người dùng muốn.
 *
 * @param action  tên việc, ví dụ EXPENSE_ADD
 * @param command câu lệnh chuẩn sẽ chạy khi người dùng đồng ý
 * @param lesson  mẫu câu để nhớ khi người dùng xác nhận là đúng, null nếu không cần nhớ
 */
public record Suggestion(String action, String command, Map<String, String> fields, PhraseLesson lesson) {

    public static Suggestion of(String action, String command) {
        return new Suggestion(action, command, Map.of(), null);
    }

    public Suggestion with(String name, Object value) {
        var copy = new LinkedHashMap<>(fields);
        if (value != null) copy.put(name, value.toString());
        return new Suggestion(action, command, copy, lesson);
    }

    public Suggestion learning(PhraseLesson what) {
        return new Suggestion(action, command, fields, what);
    }
}
