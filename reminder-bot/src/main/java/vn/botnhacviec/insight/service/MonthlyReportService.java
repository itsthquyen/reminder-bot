package vn.botnhacviec.insight.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;

/** Tổng kết tiền của một tháng: xem ngay, hoặc tự gửi vào sáng mùng 1. */
public interface MonthlyReportService {

    /** “bật tổng kết tháng”, “tắt tổng kết tháng”, “tổng kết tháng trước”. */
    Optional<FeatureResult> say(FeatureMessage message);

    /** Nút dưới tổng kết tháng. */
    Optional<FeatureResult> press(FeatureMessage message, String data);

    /** Tháng đang chạy thì tính tới hôm nay. Rỗng khi tháng đó chưa ghi gì. */
    Optional<OutgoingMessage> report(long userId, YearMonth month, LocalDate today);

    boolean on(long userId);

    void turn(long userId, boolean on);

    /** Gửi cho những người đã tới giờ. Trả về số người nhận. */
    int sendDue();
}
