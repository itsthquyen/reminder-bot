package vn.botnhacviec.aihelp.dto;

/**
 * Một câu lạ mà người dùng đã xác nhận là hiểu đúng. Tên người vẫn ở dạng che, số có mặt ở cả hai vế thành {1}, {2},
 * nên lần sau đổi tên hoặc đổi số vẫn nhận ra.
 *
 * @param phrase  câu người dùng nói, chữ thường, bỏ dấu
 * @param command câu lệnh tương ứng
 */
public record PhraseLesson(String phrase, String command) {
}
