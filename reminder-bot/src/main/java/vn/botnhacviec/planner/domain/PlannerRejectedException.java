package vn.botnhacviec.planner.domain;

/** Lệnh không chạy được. Nội dung là câu trả lời cho người dùng. */
public class PlannerRejectedException extends RuntimeException {

    public PlannerRejectedException(String message) {
        super(message);
    }
}
