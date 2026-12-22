package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Đưa câu nhắn tới đúng tính năng mới. Thêm tính năng chỉ cần thêm một FeatureHandler. */
public interface FeatureRouterService {

    /** Tiền tố của mọi nút bấm thuộc các tính năng này. */
    String BUTTON_PREFIX = "f:";

    Optional<FeatureResult> route(UserContext context, String text);

    /** data có dạng f:tên-tính-năng:nội-dung. */
    Optional<FeatureResult> press(UserContext context, String data);
}
