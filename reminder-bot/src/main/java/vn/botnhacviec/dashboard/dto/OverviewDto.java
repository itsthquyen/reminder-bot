package vn.botnhacviec.dashboard.dto;

import java.util.List;

public record OverviewDto(MeDto me, List<ReminderDto> today, List<ReminderDto> upcoming, List<TaskDto> myTasks,
                       List<NoteDto> recentNotes, long pendingCount, long noteCount, int groupCount) {
}
