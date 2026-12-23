package vn.botnhacviec.flashcard.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Buổi ôn: hỏi từng thẻ, nghe chấm, hỏi thẻ kế. */
public interface FlashcardSessionService {

    /** Câu bắt đầu ôn. talking là đang nói về thẻ. */
    Optional<FeatureResult> start(FeatureMessage message, boolean talking);

    /** Câu nói trong lúc ôn. */
    Optional<FeatureResult> during(FeatureMessage message, FeatureContext context);

    Optional<FeatureResult> press(FeatureMessage message, String data);
}
