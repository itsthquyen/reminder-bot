package vn.botnhacviec.weatheralert.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Câu hỏi thêm sau khi bot báo mưa: mưa tới mấy giờ, có to không, cần mang gì. */
public interface RainQuestionReader {

    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
