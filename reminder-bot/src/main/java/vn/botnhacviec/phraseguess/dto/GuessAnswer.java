package vn.botnhacviec.phraseguess.dto;

import java.util.List;

/**
 * Bot nên làm gì với câu vừa đoán. Đúng một trong ba phần đầu khác null.
 *
 * @param command câu lệnh chuẩn chạy luôn, chỉ với câu xem
 * @param say     trả lời bằng câu này
 * @param ask     hỏi lại, kèm các lựa chọn
 */
public record GuessAnswer(String command, String say, String ask, List<Option> options) {

    /** Chữ trên nút, câu lệnh sẽ chạy khi bấm, và tên việc để đo. */
    public record Option(String label, String command, String intent) {

        public Option(String label, String command) {
            this(label, command, "");
        }
    }

    public static GuessAnswer run(String command) {
        return new GuessAnswer(command, null, null, List.of());
    }

    public static GuessAnswer say(String text) {
        return new GuessAnswer(null, text, null, List.of());
    }

    public static GuessAnswer ask(String question, List<Option> options) {
        return new GuessAnswer(null, null, question, options);
    }
}
