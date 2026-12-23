package vn.botnhacviec.dashboard.dto;

public record TaskDto(long id, String title, Long assigneeId, String assignee, String deadline,
                       String deadlineAt, String status, String group, Long groupId) {
}
