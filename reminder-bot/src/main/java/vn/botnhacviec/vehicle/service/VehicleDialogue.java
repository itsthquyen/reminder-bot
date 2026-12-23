package vn.botnhacviec.vehicle.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.vehicle.dto.VehicleTopic;

import java.util.Optional;

/** Câu nói tiếp về xe đang nói tới: mốc nhắc, số km, chi phí, câu hỏi. */
public interface VehicleDialogue {

    Optional<FeatureResult> answer(FeatureMessage message, VehicleTopic topic);
}
