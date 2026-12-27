package vn.botnhacviec.planner.dto;

import static vn.botnhacviec.planner.constants.PlannerServiceImplText.*;

/**
 * Kết quả một lệnh /plan.
 *
 * @param scope   mã nhóm khi điều khiển nhóm từ chat riêng, 0 khi làm ngay tại chỗ
 * @param feature số của chức năng, 0 nếu không có
 * @param code    mã của bản xem trước, hoặc mã hoàn tác sau khi lưu; null nếu không có
 */
public record PlannerOutcome(State state, String text, long scope, int feature, String code) {

    public enum State { SHOWN, PREVIEW, SAVED, CANCELLED, REJECTED }

    public static PlannerOutcome rejected(String text) {
        return new PlannerOutcome(State.REJECTED, text, 0, 0, null);
    }

    /** Dạng chữ thuần, kèm dòng lệnh để xác nhận bằng cách gõ. */
    public String typed() {
        if (state != State.PREVIEW) return text;
        String prefix = scope == 0 ? LENH : LENH + "@" + scope + " ";
        return text + "\n" + prefix + LUU + code + "\n" + prefix + SUA_SO_O_GIA_TRI_MOI + prefix + HUY_10_PHUT;
    }
}
