package vn.botnhacviec.note.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.note.service.NoteService.NoteView;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;

/**
 * Trợ lý cá nhân: lưu ghi chú chữ/ảnh, đọc ảnh bằng AI, trả lời câu hỏi chỉ dựa trên dữ liệu của người dùng.
 * Không có AI vẫn chạy: tìm theo từ khóa.
 */
public interface AssistantService {

    /** Nơi gửi trả lời (chữ + ảnh) — ConversationService cung cấp theo nền tảng đang chat. */
    interface Out {
        void send(OutgoingMessage m);

        void sendPhoto(NoteView note, String caption);

        default String scope() { return "default"; }
        default void focusNotes(List<Long> ids) {}
    }

    boolean aiEnabled();

    // ------------------------------------------------------------------ lưu
    OutgoingMessage saveText(AppUser user, String text, Out out);

    /**
     * Lưu ảnh: trả lời ngay "đã lưu", rồi (nếu có AI) đọc ảnh ở luồng khác và gửi kết quả sau.
     *
     * @param bytes ảnh gốc (null nếu không tải được)
     */
    void savePhoto(AppUser user, String channel, String photoRef, byte[] bytes, String caption, Out out);

    // ------------------------------------------------------------------ xem / xóa / tìm
    void list(AppUser user, Out out, int offset);

    /** Tìm theo từ khóa (không dùng AI). @return false nếu không thấy gì */
    boolean search(AppUser user, String query, Out out);

    // ------------------------------------------------------------------ hỏi đáp

    /**
     * Trả lời câu hỏi bằng dữ liệu của người dùng. Có AI: trả lời tự nhiên. Không có AI (hoặc AI lỗi): tìm từ khóa.
     *
     * @return false nếu không có gì để trả lời (không AI và không ghi chú nào khớp)
     */
    boolean answer(AppUser user, String question, Out out);

    /** Gửi câu trả lời: bỏ các dấu [ANH:#12] khỏi chữ, rồi gửi những ảnh đó (chỉ ảnh của chính người dùng). */
    void deliver(AppUser user, String answer, List<NoteView> all, Out out);

    void clearMemory(Long uid);
}
