package vn.botnhacviec.insight.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Nhắc ghi thu chi cuối ngày, và lời mời bật một lần. */
public interface MoneyHabitService {

    /** “nhắc ghi chi tiêu 21h”, “tắt nhắc ghi chi tiêu”. */
    Optional<FeatureResult> say(FeatureMessage message);

    /** Nút của lời mời, của tin nhắc và của tổng kết tuần. */
    Optional<FeatureResult> press(FeatureMessage message, String data);

    /** Nhắc những người đã tới giờ mà chưa ghi gì. Trả về số người được nhắc. */
    int sendEvening();
}
