package vn.botnhacviec.healthmetric.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.healthmetric.constants.HealthMetricKind;

import java.util.Optional;

/** Trả lời câu hỏi về số đo đã ghi. */
public interface HealthReportReader {

    Optional<FeatureResult> answer(FeatureMessage message, HealthMetricKind kind, String person);
}
