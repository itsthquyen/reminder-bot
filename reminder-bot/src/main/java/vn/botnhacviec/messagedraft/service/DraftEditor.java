package vn.botnhacviec.messagedraft.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.messagedraft.dto.Draft;

import java.util.Optional;

/** Chỉnh bản nháp theo lời người dùng: đổi giọng, đổi chi tiết, chọn mẫu, giữ lại. */
public interface DraftEditor {

    Optional<FeatureResult> edit(FeatureMessage message, Draft draft);
}
