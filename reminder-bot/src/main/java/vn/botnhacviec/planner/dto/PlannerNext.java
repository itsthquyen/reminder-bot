package vn.botnhacviec.planner.dto;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.planner.dto.PlannerAction;

/** Bước tiếp theo: hoặc một màn hình, hoặc một lệnh đã đủ thông tin để chạy. */
public record PlannerNext(OutgoingMessage screen, String command, PlannerAction action, long scope) {

    public static PlannerNext show(OutgoingMessage screen) {
        return new PlannerNext(screen, null, null, 0);
    }
}
