package vn.botnhacviec.household.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.household.dto.HouseholdBook;

import java.util.Optional;

/** Mời, phân quyền, cho ra khỏi ví, giải tán. */
public interface HouseholdPeopleDialogue {

    Optional<FeatureResult> answer(FeatureMessage message, HouseholdBook book, FeatureContext context);

    /** Nhập mã mời. */
    Optional<FeatureResult> join(FeatureMessage message);
}
