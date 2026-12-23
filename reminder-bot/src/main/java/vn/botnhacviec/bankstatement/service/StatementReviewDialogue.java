package vn.botnhacviec.bankstatement.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Duyệt bản nháp sao kê bằng lời: đổi nhóm, bỏ dòng, ghi, hoàn tác. */
public interface StatementReviewDialogue {

    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
