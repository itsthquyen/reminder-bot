package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.feature.dto.FeatureResult;

/**
 * Phần còn phải làm sau khi nhận một tệp, ảnh hoặc tin nhắn thoại.
 *
 * @param feature tính năng đã nhận tệp này, null nếu không có
 * @param spoken  lời nói đã chuyển thành chữ, null nếu không phải tin thoại
 */
public record ReceivedFile(FeatureResult feature, String spoken) {

    public static final ReceivedFile DONE = new ReceivedFile(null, null);
}
