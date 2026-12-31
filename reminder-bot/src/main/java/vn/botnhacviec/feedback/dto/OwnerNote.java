package vn.botnhacviec.feedback.dto;

import vn.botnhacviec.feedback.constants.NoteKind;

/** Một lời nhắn tới người làm bot, đã che tên và số. */
public record OwnerNote(long id, long userId, NoteKind kind, String text, long createdAt) {
}
