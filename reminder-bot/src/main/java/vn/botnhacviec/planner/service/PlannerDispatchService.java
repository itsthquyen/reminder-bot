package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Turn;

/** Đưa lệnh /plan tới đúng nhóm việc: lịch, việc, tiền, nhà, trực, nhóm. */
public interface PlannerDispatchService {

    /** Trả về câu trả lời; đổi gì thì ghi vào t. */
    String execute(Turn t);
}
