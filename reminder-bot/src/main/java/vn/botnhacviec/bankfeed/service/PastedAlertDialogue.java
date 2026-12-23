package vn.botnhacviec.bankfeed.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Người dùng dán tin báo của ngân hàng vào chat: đọc, hỏi, đồng ý mới ghi. */
public interface PastedAlertDialogue {

    /** Rỗng khi câu không phải tin báo của ngân hàng. */
    Optional<FeatureResult> read(FeatureMessage message);

    /** Trả lời “ghi” hoặc “thôi” sau khi bot vừa hỏi. */
    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);

    /** Bấm nút dưới câu hỏi đó; rỗng khi đã hết hạn. */
    Optional<FeatureResult> press(FeatureMessage message, boolean yes);
}
