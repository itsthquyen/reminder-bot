package vn.botnhacviec.aihelp.service;

import vn.botnhacviec.aihelp.dto.Suggestion;
import vn.botnhacviec.feature.dto.FeatureMessage;

import java.util.Optional;

/** Một cách đoán ý câu khó. */
public interface PhraseGuesser {

    Optional<Suggestion> guess(FeatureMessage message);
}
