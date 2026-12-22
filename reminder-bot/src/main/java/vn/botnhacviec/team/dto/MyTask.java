package vn.botnhacviec.team.dto;

import vn.botnhacviec.team.domain.Task;

public record MyTask(Task task, String workspaceName) {
}
