package vn.botnhacviec.dashboard.service;

import vn.botnhacviec.dashboard.dto.GroupDetailDto;
import vn.botnhacviec.dashboard.dto.GroupSummaryDto;
import vn.botnhacviec.dashboard.dto.TaskDto;

import java.util.List;

/** Phần nhóm và việc nhóm trên trang tổng quan. Mọi thao tác đều kiểm tra người dùng có trong nhóm. */
public interface TeamDashboardService {

    /** Các nhóm của người dùng kèm số việc. */
    List<GroupSummaryDto> groups(long uid);

    /** Thành viên và việc của một nhóm. */
    GroupDetailDto group(long uid, long groupId);

    /** Giao việc từ web: "làm slide thứ 5 20h" + người được giao (mặc định: chính mình). Báo vào nhóm chat. */
    TaskDto assign(long uid, long groupId, String text, Long assigneeId);

    /** Đánh dấu xong hoặc hủy việc. */
    void changeTask(long uid, long taskId, boolean done);

    /** Việc đang mở của người dùng ở mọi nhóm. */
    List<TaskDto> myTasks(long uid);
}
