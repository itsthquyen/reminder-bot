package vn.botnhacviec.teamfund.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.teamfund.dto.FundBoard;

import java.util.Optional;

/** Ghi đóng tiền, chi, ứng, trả lại. Chỉ thủ quỹ được ghi; người khác chỉ báo đã chuyển. */
public interface FundMoneyDialogue {

    Optional<FeatureResult> answer(GroupMessage message, FundBoard board, FeatureContext talk);

    /** “Nam đóng rồi” khi nhóm không còn đang nói về quỹ: chỉ nhận khi thủ quỹ nói về người đã biết. */
    Optional<FeatureResult> paidLater(GroupMessage message, FundBoard board);
}
