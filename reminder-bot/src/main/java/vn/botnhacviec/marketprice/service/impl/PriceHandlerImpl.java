package vn.botnhacviec.marketprice.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.dto.PriceTalk;

import java.util.Optional;

import static vn.botnhacviec.marketprice.constants.PricePatterns.*;

/** “Tỷ giá đô hôm nay”, “100 euro bằng bao nhiêu tiền Việt”, “theo dõi đô giúp mình”. */
@Service
public class PriceHandlerImpl implements FeatureHandler {

    private final PriceQuestionDialogueImpl questions;
    private final PriceConvertDialogueImpl conversions;
    private final PriceWatchDialogueImpl watching;

    public PriceHandlerImpl(PriceQuestionDialogueImpl questions, PriceConvertDialogueImpl conversions, PriceWatchDialogueImpl watching) {
        this.questions = questions;
        this.conversions = conversions;
        this.watching = watching;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.MARKET_PRICE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        if (OWES_FOREIGN.matcher(message.folded()).matches()) return conversions.answer(message, null, "");
        if (NOT_A_PRICE.matcher(message.folded()).matches()) return Optional.empty();
        return watching.answer(message, null, "").or(() -> conversions.answer(message, null, "")).or(() -> questions.answer(message, null, ""));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.value().isEmpty()) return Optional.empty();
        var talk = PriceTalk.decode(context.value());
        if (context.at(PriceConstants.WATCH_STEP)) return watching.answer(message, talk, context.step());
        var first = context.at(PriceConstants.CONVERT_STEP) ? conversions.answer(message, talk, context.step())
                : questions.answer(message, talk, context.step()).or(() -> conversions.answer(message, talk, context.step()));
        return first.or(() -> watching.answer(message, null, ""));
    }
}
