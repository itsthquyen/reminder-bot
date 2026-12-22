package vn.botnhacviec.dashboard.dto;

public record NoteDto(long id, String kind, String content, String aiText, String createdAt, boolean photo) {
}
