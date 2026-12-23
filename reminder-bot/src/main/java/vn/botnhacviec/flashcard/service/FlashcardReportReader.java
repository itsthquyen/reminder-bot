package vn.botnhacviec.flashcard.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Tiến độ học: tuần này, chuỗi ngày, từ hay quên, bao giờ học hết. */
public interface FlashcardReportReader {

    Optional<FeatureResult> answer(FeatureMessage message);
}
