package vn.botnhacviec.dashboard.dto;

import java.util.List;

public record GroupDetailDto(long id, String name, String role, List<GroupMemberDto> members, List<TaskDto> tasks) {
}
