package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.dto.SpokenMatch;

/** Đoán lệnh /plan từ câu nói tự nhiên, theo bộ câu đã học. */
public interface SpokenCommandService {

    /**
     * @param previous khóa của việc vừa làm, null nếu không có
     * @return null nếu câu không giống lệnh nào
     */
    SpokenMatch parse(String input, String previous);
}
