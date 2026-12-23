package vn.botnhacviec.journal.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Đọc lại, tìm, thống kê nhật ký. */
public interface JournalReader {

    /** context null khi trước đó không nói về nhật ký. */
    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
