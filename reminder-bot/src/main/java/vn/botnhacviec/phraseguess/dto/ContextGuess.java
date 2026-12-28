package vn.botnhacviec.phraseguess.dto;

/**
 * @param act      khóa của ContextAct, hoặc “none”
 * @param sure     độ chắc từ 0 tới 1
 * @param command  câu gọn thay cho câu người dùng; null nếu câu không nhờ làm gì
 * @param gentle  làm nhầm cũng không hại gì: chỉ xem, hoặc phần lõi còn hỏi lại
 */
public record ContextGuess(String act, double sure, String command, boolean gentle) {
}
