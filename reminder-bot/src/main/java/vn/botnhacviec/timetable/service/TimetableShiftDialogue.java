package vn.botnhacviec.timetable.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Ca làm: khai báo, đổi ca, hỏi ca. */
public interface TimetableShiftDialogue {

    /** context null khi trước đó không nói về lịch học. */
    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
