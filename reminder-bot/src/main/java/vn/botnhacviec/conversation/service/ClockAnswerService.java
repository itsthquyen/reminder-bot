package vn.botnhacviec.conversation.service;

import vn.botnhacviec.feature.dto.FeatureMessage;

import java.util.Optional;

/** Trả lời “mấy giờ rồi”, “bây giờ bên Nhật mấy giờ”, “hôm nay ngày mấy”. */
public interface ClockAnswerService {

    Optional<String> answer(FeatureMessage message);
}
