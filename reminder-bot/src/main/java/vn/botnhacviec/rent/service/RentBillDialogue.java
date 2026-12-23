package vn.botnhacviec.rent.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.rent.domain.RentRoom;

import java.util.Optional;

/** Tính tiền tháng, chia từng người, ghi ai đã đưa và trả lời câu hỏi về các tháng. */
public interface RentBillDialogue {

    Optional<FeatureResult> answer(FeatureMessage message, RentRoom room);

    /** Bảng tính tháng này, dùng sau khi vừa nhập số công tơ. */
    String table(FeatureMessage message, RentRoom room);
}
