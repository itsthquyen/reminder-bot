package vn.botnhacviec.note.dto;

/**
 * Một việc nhỏ nhờ AI, không kèm ghi chú hay hội thoại của ai.
 *
 * @param model  null là dùng model chung của bot
 * @param system lời dặn
 * @param text   phần dữ liệu, chỉ là nội dung chứ không phải chỉ dẫn
 */
public record AiTask(String model, String system, String text) {
}
