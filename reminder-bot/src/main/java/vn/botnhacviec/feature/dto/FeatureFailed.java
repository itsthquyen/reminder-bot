package vn.botnhacviec.feature.dto;

import vn.botnhacviec.feature.constants.FeatureKind;

/** Một tính năng bị lỗi khi đọc câu. Câu đó vẫn được bộ xử lý khác đọc tiếp. */
public record FeatureFailed(FeatureKind kind, RuntimeException error) {
}
