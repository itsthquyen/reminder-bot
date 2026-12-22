package vn.botnhacviec.note.service;

import vn.botnhacviec.note.domain.Note;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/** Lưu, đọc, tìm, xóa ghi chú cá nhân. Mã hóa/giải mã ở đây — phần còn lại của app chỉ thấy chữ thường. */
public interface NoteService {

    /** Ghi chú đã giải mã. */
    record NoteView(long id, Note.Kind kind, String content, String aiText, String mediaChannel,
                           String mediaRef, String mediaType, boolean hasBackup, Instant createdAt) {

        public boolean isPhoto() {
            return kind == Note.Kind.PHOTO;
        }

        /** Toàn bộ chữ để tìm kiếm / đưa cho AI. */
        public String fullText() {
            return ((content == null ? "" : content) + " " + (aiText == null ? "" : aiText)).strip();
        }
    }

    record DeletionTarget(boolean photo, Instant updatedAt) {}

    Optional<NoteView> latestPhoto(Long userId);

    NoteView saveText(Long userId, String text);

    /**
     * Lưu ảnh: ghi chú + bản sao lưu đã mã hóa trên đĩa (nếu tải được ảnh).
     *
     * @param bytes ảnh gốc; null nếu không tải được (vẫn gửi lại được qua mã ảnh của nền tảng)
     */
    NoteView savePhoto(Long userId, String caption, String channel, String ref, byte[] bytes, String mediaType);

    void setAiText(long noteId, String aiText);

    List<NoteView> all(Long userId);

    Optional<NoteView> find(Long userId, long noteId);

    boolean updateUnchanged(Long uid,long id,String text,Instant expected);

    boolean updateContent(Long userId, long noteId, String content);

    long count(Long userId);

    /** Ảnh gốc (giải mã từ bản sao lưu), nếu có. */
    Optional<byte[]> readBackup(NoteView v);

    Optional<DeletionTarget> deletionTarget(Long userId, long id);

    boolean deleteUnchanged(Long userId, long id, Instant updatedAt);

    /** Xóa vĩnh viễn ghi chú và bản sao lưu ảnh. */
    boolean delete(Long userId, long noteId);

    /** Date filters refer to when the user saved a note, not dates mentioned in its body. */
    List<NoteView> lookup(Long uid, ZoneId zone, String query, int limit);

    /** Tìm theo từ khóa (không phân biệt dấu, hoa/thường). Trả về tối đa {@code limit} kết quả khớp nhất. */
    List<NoteView> search(List<NoteView> all, String query, int limit);
}
