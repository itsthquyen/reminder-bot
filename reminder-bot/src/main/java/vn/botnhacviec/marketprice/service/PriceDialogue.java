package vn.botnhacviec.marketprice.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.marketprice.dto.PriceTalk;

import java.util.Optional;

/** Một phần cuộc nói chuyện về giá. */
public interface PriceDialogue {

    /** talk null khi chưa nói về giá nào. step là bước đang nói dở. */
    Optional<FeatureResult> answer(FeatureMessage message, PriceTalk talk, String step);
}
