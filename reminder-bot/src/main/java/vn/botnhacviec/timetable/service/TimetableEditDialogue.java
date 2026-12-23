package vn.botnhacviec.timetable.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Chỉnh môn đang nói tới, ghi nghỉ, học bù và xóa. */
public interface TimetableEditDialogue {

    /** context null khi trước đó không nói về lịch học. */
    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
