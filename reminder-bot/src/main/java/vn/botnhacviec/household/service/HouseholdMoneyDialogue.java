package vn.botnhacviec.household.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.household.dto.HouseholdBook;

import java.util.Optional;

/** Ghi, sửa và hỏi tiền trong ví chung. */
public interface HouseholdMoneyDialogue {

    /** plain: câu chi trơn như “tiền chợ 200k” cũng ghi vào ví này. */
    Optional<FeatureResult> write(FeatureMessage message, HouseholdBook book, boolean plain);

    Optional<FeatureResult> ask(FeatureMessage message, HouseholdBook book);
}
