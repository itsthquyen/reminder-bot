package vn.botnhacviec.nag.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Đặt lời nhắc lặp tính từ lúc làm xong, hoặc luân phiên người làm. */
public interface ReminderCareDialogue {

    Optional<FeatureResult> say(FeatureMessage message);
}
