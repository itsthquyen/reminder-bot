package vn.botnhacviec.feature.dto;

/** Một tính năng vừa xử lý một câu. Bộ đo hội thoại nghe sự kiện này để chấm điểm. */
public record FeatureActed(long accountId, FeatureResult result) {
}
