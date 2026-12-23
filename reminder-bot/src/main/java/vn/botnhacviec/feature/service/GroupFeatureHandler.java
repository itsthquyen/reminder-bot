package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;

import java.util.Optional;

/**
 * Một tính năng dùng trong nhóm chat. Câu không gọi đích danh bot thì chỉ trả lời khi chắc chắn là nói với bot,
 * còn lại phải im lặng.
 */
public interface GroupFeatureHandler {

    FeatureKind kind();

    /** Câu mở đầu, đủ nghĩa một mình. */
    Optional<FeatureResult> handle(GroupMessage message);

    /** Câu nói tiếp khi nhóm vừa nói về tính năng này. */
    default Optional<FeatureResult> followUp(GroupMessage message, FeatureContext talk) {
        return Optional.empty();
    }

    /** Có người bấm nút. Câu trả lời thay cho nội dung tin có nút. */
    default Optional<FeatureResult> press(GroupMessage message, String data) {
        return Optional.empty();
    }
}
