package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.domain.SpokenMemory;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.SpokenRequest;
import vn.botnhacviec.planner.dto.SpokenSession;

import java.util.List;
import java.util.Map;

/** Nối các câu nói liên tiếp thành một lệnh /plan đủ thông tin. */
public interface SpokenTurnService {

    /** Việc vừa làm trong cuộc trò chuyện này, null nếu không còn nhớ. */
    SpokenMemory previous(SpokenSession session);

    void remember(SpokenSession session, String key, long scope, Map<Integer, String> fields, String code, boolean askGroup);

    void clear(SpokenSession session);

    /** Null nếu câu không phải lệnh /plan. */
    SpokenRequest parse(SpokenSession session, String text, SpokenMemory previous);

    /** Mở biểu mẫu, giữ nguyên chữ người dùng nói để đối chiếu với danh sách thật ở bước sau. */
    PlannerForm begin(SpokenSession session, SpokenRequest request, long scope);

    /** Câu trả lời gồm cả ngày lẫn giờ. Null nếu không phải. */
    PlannerForm combined(PlannerForm form, PlannerAction action, String said);

    /** Điền các ô đã nói sẵn trong câu, dừng ở ô đầu tiên còn thiếu. */
    PlannerForm supply(Turn turn, PlannerAction action, PlannerForm form);

    /** Đổi chữ người dùng nói thành giá trị của một ô. Null nếu không rõ. */
    String resolve(Turn turn, PlannerField field, String raw, List<String> prior);
}
