package vn.botnhacviec.timetable.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Trả lời các câu hỏi về lịch học. */
public interface TimetableQuestionDialogue {

    /** context null khi trước đó không nói về lịch học. */
    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
