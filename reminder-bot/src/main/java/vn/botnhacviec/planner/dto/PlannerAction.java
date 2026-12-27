package vn.botnhacviec.planner.dto;

import vn.botnhacviec.planner.constants.PlannerArea;

import java.util.List;

/**
 * Một việc trong menu /plan.
 *
 * @param area    nhóm trong menu, null nếu chỉ mở từ nút khác
 * @param command lệnh sẽ chạy, {0} là câu trả lời đầu tiên
 * @param access  ai và ở đâu dùng được
 */
public record PlannerAction(String key, PlannerArea area, String label, String command, Access access, List<PlannerField> fields) {

    public enum Access {
        /** Chat riêng, dữ liệu của mình. */
        MINE,
        /** Chat riêng và cả trong nhóm. */
        SHARED,
        /** Thành viên nhóm. */
        MEMBER,
        /** Quản trị viên nhóm. */
        ADMIN,
        /** Thành viên, nhưng chỉ trong chat riêng. */
        MEMBER_PRIVATE,
        /** Quản trị viên, nhưng chỉ trong chat riêng. */
        ADMIN_PRIVATE;

        public boolean allows(boolean group, boolean privateChannel, boolean admin) {
            return switch (this) {
                case MINE -> !group;
                case SHARED -> true;
                case MEMBER -> group;
                case ADMIN -> group && admin;
                case MEMBER_PRIVATE -> group && privateChannel;
                case ADMIN_PRIVATE -> group && privateChannel && admin;
            };
        }
    }
}
