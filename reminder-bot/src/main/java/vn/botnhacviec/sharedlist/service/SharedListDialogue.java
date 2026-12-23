package vn.botnhacviec.sharedlist.service;

import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.sharedlist.dto.ListTalk;

import java.util.Optional;

/** Phần nói chuyện chung của danh sách: thêm, nhận mua, mua xong, hỏi còn gì. */
public interface SharedListDialogue {

    Optional<FeatureResult> answer(ListTalk talk);
}
