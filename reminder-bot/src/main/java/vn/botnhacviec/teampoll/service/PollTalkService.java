package vn.botnhacviec.teampoll.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;

import java.util.Optional;

/** Chỉnh, chốt và hỏi kết quả bình chọn khi nhóm đang nói về nó. */
public interface PollTalkService {

    Optional<FeatureResult> answer(GroupMessage message, FeatureContext talk);
}
