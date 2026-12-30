package vn.botnhacviec.feature.dto;

import vn.botnhacviec.feature.constants.FeatureKind;

/** Người dùng vừa nói hoặc bấm nút của một tính năng. */
public record FeatureUsed(long userId, FeatureKind kind) {
}
