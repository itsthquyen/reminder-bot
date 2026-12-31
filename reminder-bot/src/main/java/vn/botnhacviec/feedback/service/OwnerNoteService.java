package vn.botnhacviec.feedback.service;

import vn.botnhacviec.feedback.constants.NoteKind;
import vn.botnhacviec.feedback.dto.OwnerNote;

import java.util.List;

/** Lời nhắn từ người dùng tới người làm bot. */
public interface OwnerNoteService {

    /** Che tên và số, lưu lại rồi chuyển cho người làm bot. Trả về câu trả lời cho người gửi. */
    String send(long userId, NoteKind kind, String text);

    /** Người này được xem lời nhắn của mọi người. */
    boolean canRead(long userId);

    /** Các lời nhắn gần đây, mới nhất trước. */
    List<OwnerNote> latest();
}
