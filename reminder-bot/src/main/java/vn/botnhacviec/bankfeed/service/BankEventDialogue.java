package vn.botnhacviec.bankfeed.service;

import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Trả lời cho một giao dịch vừa báo: ghi, bỏ qua, tính là nợ, chia đôi. */
public interface BankEventDialogue {

    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);

    FeatureResult accept(FeatureMessage message, BankFeedEvent event, String category);

    FeatureResult skip(FeatureMessage message, BankFeedEvent event);
}
