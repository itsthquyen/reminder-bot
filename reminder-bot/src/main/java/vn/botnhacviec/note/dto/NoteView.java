package vn.botnhacviec.note.dto;

import vn.botnhacviec.note.domain.Note;

import java.time.Instant;

/** Ghi chú đã giải mã. */
public record NoteView(long id, Note.Kind kind, String content, String aiText, String mediaChannel,
                       String mediaRef, String mediaType, boolean hasBackup, Instant createdAt) {

    public boolean isPhoto() {
        return kind == Note.Kind.PHOTO;
    }

    /** Toàn bộ chữ để tìm kiếm / đưa cho AI. */
    public String fullText() {
        return ((content == null ? "" : content) + " " + (aiText == null ? "" : aiText)).strip();
    }
}
