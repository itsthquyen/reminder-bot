package vn.botnhacviec.sharedlist.service;

import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.sharedlist.dto.ListTalk;

import java.util.Optional;

/** Hỏi và chỉnh cả danh sách: còn gì, ai giữ, chia việc, tổng tiền, đóng. */
public interface SharedListOverview {

    Optional<FeatureResult> answer(ListTalk talk);
}
