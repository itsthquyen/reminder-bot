package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Một tính năng nghe tin nhắn riêng. Trả rỗng khi câu không thuộc phần mình. */
public interface FeatureHandler {

    FeatureKind kind();

    /** Câu tự đủ nghĩa, không cần biết trước đó nói gì. */
    Optional<FeatureResult> handle(FeatureMessage message);

    /** Câu nói tiếp khi tính năng này đang nói dở. */
    default Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        return Optional.empty();
    }

    /** Câu kể tiếp không có dấu hiệu gì, ví dụ viết thêm vào nhật ký. Chỉ hỏi tới khi không tính năng nào nhận ra câu đó. */
    default Optional<FeatureResult> absorb(FeatureMessage message, FeatureContext context) {
        return Optional.empty();
    }

    /** Người dùng gửi một tệp hoặc ảnh. message là chú thích, có thể rỗng. */
    default Optional<FeatureResult> receive(FeatureMessage message, String fileName, byte[] data) {
        return Optional.empty();
    }

    /** Người dùng bấm nút của tính năng. data là phần sau tên tính năng. */
    default Optional<FeatureResult> press(FeatureMessage message, String data) {
        return Optional.empty();
    }
}
