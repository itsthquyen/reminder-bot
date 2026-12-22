package vn.botnhacviec.team.dto;

import vn.botnhacviec.team.domain.Task;

// ------------------------------------------------------------------ giao việc

public record TaskAssignment(Task task, int reminders) {
}
