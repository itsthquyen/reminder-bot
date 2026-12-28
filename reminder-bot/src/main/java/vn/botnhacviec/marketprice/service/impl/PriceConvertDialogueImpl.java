package vn.botnhacviec.marketprice.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.marketprice.constants.PriceCodes;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.dto.PriceTalk;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.PriceDialogue;
import vn.botnhacviec.marketprice.utils.AmountReader;
import vn.botnhacviec.marketprice.utils.PriceView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.marketprice.constants.PricePatterns.*;

/** Đổi ngoại tệ ra tiền Việt và ngược lại, chỉ tính chứ không giao dịch. */
@Service
public class PriceConvertDialogueImpl implements PriceDialogue {

    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private final MarketPriceService prices;
    private final FeatureContextService contexts;
    private final ExpenseEntryService book;

    public PriceConvertDialogueImpl(MarketPriceService prices, FeatureContextService contexts, ExpenseEntryService book) {
        this.prices = prices;
        this.contexts = contexts;
        this.book = book;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, PriceTalk talk, String step) {
        Matcher owes = OWES_FOREIGN.matcher(message.folded());
        if (owes.matches()) return owes(message, owes);
        Matcher convert = CONVERT.matcher(message.folded());
        if (convert.matches()) {
            var item = PriceItem.in(message.original(convert, 2)).filter(i -> i.kind() == PriceKind.FX);
            var amount = AmountReader.read(convert.group(1));
            if (item.isPresent() && amount.isPresent()) return Optional.of(convert(message, PriceTalk.of(item.get()).amount(amount.get())));
        }
        return talk == null || talk.amount() == null ? Optional.empty() : record(message, talk).or(() -> more(message, talk));
    }

    /** “Hùng nợ mình 500 đô”: sổ nợ tính bằng đồng nên đổi ra rồi mới ghi. */
    private Optional<FeatureResult> owes(FeatureMessage message, Matcher owes) {
        var item = PriceItem.in(message.original(owes, 3)).filter(i -> i.kind() == PriceKind.FX);
        var amount = AmountReader.read(owes.group(2));
        var rate = item.flatMap(prices::quote);
        if (amount.isEmpty() || rate.isEmpty()) return Optional.empty();
        var talk = PriceTalk.of(item.get()).amount(amount.get()).side(true);
        long vnd = rounded(talk, rate.get().sell().multiply(amount.get())).longValue();
        return Optional.of(convert(message, talk).as(PriceCodes.DEBT_ADD).run(PriceMessages.OWES_COMMAND.formatted(message.original(owes, 1), vnd)));
    }

    private void open(FeatureMessage message, PriceTalk talk) {
        contexts.open(message.accountId(), FeatureKind.MARKET_PRICE, PriceConstants.CONVERT_STEP, talk.encode());
    }

    private Optional<BigDecimal> rate(PriceTalk talk) {
        return prices.quote(talk.item()).map(q -> talk.sellSide() ? q.sell() : q.buy());
    }

    private static BigDecimal rounded(PriceTalk talk, BigDecimal vnd) {
        return talk.rounded() ? vnd.divide(THOUSAND, 0, RoundingMode.HALF_UP).multiply(THOUSAND) : vnd.setScale(0, RoundingMode.HALF_UP);
    }

    private FeatureResult convert(FeatureMessage message, PriceTalk talk) {
        open(message, talk);
        var result = FeatureResult.of(PriceCodes.PRICE_CONVERT).with(ResultFields.CODE, talk.item().name())
                .with(ResultFields.AMOUNT, talk.amount().stripTrailingZeros().toPlainString());
        return result.say(rate(talk).map(r -> PriceMessages.CONVERTED.formatted(PriceView.number(talk.amount()), talk.item().label(),
                PriceView.money(rounded(talk, r.multiply(talk.amount()))),
                talk.sellSide() ? PriceMessages.SIDE_SELL : PriceMessages.SIDE_BUY, PriceView.money(r))).orElse(PriceMessages.SOURCE_DOWN));
    }

    private Optional<FeatureResult> more(FeatureMessage message, PriceTalk talk) {
        String said = message.folded();
        Matcher other = OTHER_AMOUNT.matcher(said);
        if (other.matches()) {
            var amount = AmountReader.read(other.group(1));
            if (amount.isPresent()) return Optional.of(convert(message, talk.amount(amount.get())));
        }
        Matcher back = BACKWARDS.matcher(said);
        var vnd = MoneyWordsReader.first(message.text());
        if (back.matches() && vnd.isPresent()) return Optional.of(backwards(message, talk, vnd.getAsLong()));
        if (SELL_SIDE.matcher(said).matches()) return Optional.of(convert(message, talk.side(true)).with(ResultFields.SIDE, "sell"));
        if (BUY_SIDE.matcher(said).matches()) return Optional.of(convert(message, talk.side(false)).with(ResultFields.SIDE, "buy"));
        if (ROUND.matcher(said).matches()) return Optional.of(convert(message, talk.round()).with(ResultFields.ROUND, true));
        Matcher currency = MORE.matcher(said);
        if (!currency.matches() || currency.group(1).split(" ").length > 4 || HAS_DIGIT.matcher(currency.group(1)).matches()) return Optional.empty();
        return PriceItem.in(message.original(currency, 1)).filter(i -> i.kind() == PriceKind.FX).map(i -> convert(message, talk.item(i)));
    }

    /** Có tiền Việt, mua được bao nhiêu ngoại tệ: phải tính theo giá bán của ngân hàng. */
    private FeatureResult backwards(FeatureMessage message, PriceTalk talk, long vnd) {
        open(message, talk);
        return FeatureResult.of(PriceCodes.PRICE_CONVERT).with(ResultFields.VND, vnd).with(ResultFields.CODE, talk.item().name())
                .say(rate(talk.side(true)).map(r -> PriceMessages.CONVERTED_BACK.formatted(PriceView.money(BigDecimal.valueOf(vnd)),
                PriceView.number(BigDecimal.valueOf(vnd).divide(r, 2, RoundingMode.DOWN)), talk.item().label(), PriceMessages.SIDE_SELL,
                        PriceView.money(r))).orElse(PriceMessages.SOURCE_DOWN));
    }

    private Optional<FeatureResult> record(FeatureMessage message, PriceTalk talk) {
        String said = message.folded();
        var rate = rate(talk);
        if (rate.isEmpty()) return Optional.empty();
        long vnd = rounded(talk, rate.get().multiply(talk.amount())).longValue();
        if (SPEND.matcher(said).matches()) return Optional.of(FeatureResult.command(PriceMessages.EXPENSE_COMMAND.formatted(vnd, "")));
        Matcher wallet = SPEND_WALLET.matcher(said);
        if (wallet.matches()) return Optional.of(FeatureResult.command(PriceMessages.EXPENSE_COMMAND.formatted(vnd,
                PriceMessages.FROM_WALLET.formatted(message.original(wallet, 1)))));
        Matcher lent = LENT.matcher(said);
        if (lent.matches()) return Optional.of(FeatureResult.command(PriceMessages.DEBT_COMMAND.formatted(message.original(lent, 1), vnd)));
        Matcher label = LABEL.matcher(said);
        var latest = label.matches() ? book.latest(message.userId(), 1) : List.<EntryView>of();
        if (!latest.isEmpty()) return Optional.of(FeatureResult.of(PriceCodes.EXPENSE_LABEL).with(ResultFields.LABEL, message.original(label, 1))
                .run(PriceMessages.LABEL_COMMAND.formatted(latest.getFirst().id(), message.original(label, 1))));
        if (!REMEMBER.matcher(said).matches()) return Optional.empty();
        return Optional.of(FeatureResult.command(PriceMessages.NOTE_COMMAND.formatted(talk.item().label(),
                PriceView.DAY.format(message.today()), PriceView.money(rate.get()))));
    }
}
