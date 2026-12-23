package vn.botnhacviec.medicine.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.medicine.domain.Medicine;

import java.util.Optional;

/** Các câu hỏi về thuốc: còn bao nhiêu, tối nay uống gì, tuần này quên mấy lần. */
public interface MedicineReportReader {

    /** Câu tự đủ nghĩa. */
    Optional<FeatureResult> general(FeatureMessage message);

    /** Câu hỏi về thuốc đang nói tới. */
    Optional<FeatureResult> about(FeatureMessage message, Medicine medicine);
}
