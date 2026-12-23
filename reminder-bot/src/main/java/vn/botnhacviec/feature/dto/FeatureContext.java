package vn.botnhacviec.feature.dto;

import vn.botnhacviec.feature.constants.FeatureKind;

/**
 * Tính năng đang nói dở của một tài khoản chat.
 *
 * @param step  bước đang chờ, ví dụ CONFIRM_CLEAR; rỗng nếu chỉ vừa xem xong
 * @param value dữ liệu kèm theo của tính năng
 */
public record FeatureContext(FeatureKind kind, String step, String value) {

    public boolean at(String expected) {
        return expected.equals(step);
    }
}
