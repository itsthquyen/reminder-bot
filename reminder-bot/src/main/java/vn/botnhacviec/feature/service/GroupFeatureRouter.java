package vn.botnhacviec.feature.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Đưa câu nhắn trong nhóm tới đúng tính năng. */
public interface GroupFeatureRouter {

    /** Tiền tố của mọi nút bấm trong nhóm thuộc các tính năng này. */
    String BUTTON_PREFIX = "g:";

    /** text là nội dung đã bỏ phần gọi tên bot. Rỗng khi không tính năng nào nhận. */
    Optional<FeatureResult> route(IncomingMessage source, String text, boolean addressed);

    Optional<FeatureResult> press(IncomingMessage callback);
}
