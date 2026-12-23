package vn.botnhacviec.insight.service;

import vn.botnhacviec.feature.dto.FeatureMessage;

/** Đang nói về hạn mức nào, kể cả khi vừa chen một câu chuyện khác. */
public interface BudgetFocusService {

    /** Tên nhóm, “Tất cả” là hạn mức chung, null là không nói về hạn mức. */
    String current(FeatureMessage message);
}
