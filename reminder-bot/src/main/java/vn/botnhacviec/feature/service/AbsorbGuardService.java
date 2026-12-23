package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.constants.FeatureKind;

/** Hỏi trước khi một tính năng nhận mọi câu còn lại, ví dụ nhật ký đang mở thì câu nào cũng thành bài viết. */
public interface AbsorbGuardService {

    /** Câu này giống một việc cụ thể của tính năng hơn là nội dung để ghi. */
    boolean isOrder(FeatureKind kind, String text);
}
