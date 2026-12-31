package vn.botnhacviec.feedback.repository;

import vn.botnhacviec.feedback.constants.NoteKind;
import vn.botnhacviec.feedback.dto.OwnerNote;

import java.util.List;

/** Bảng owner_note. */
public interface OwnerNoteRepository {

    void insert(long userId, NoteKind kind, String text, long now);

    /** Người này đã gửi mấy lời nhắn từ mốc này. */
    int countSince(long userId, long since);

    /** Của mọi người, mới nhất trước. */
    List<OwnerNote> findLatest(int limit);

    void deleteBefore(long moment);
}
