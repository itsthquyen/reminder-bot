package vn.botnhacviec.marketprice.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.marketprice.constants.PriceCodes;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.constants.PriceWords;
import vn.botnhacviec.marketprice.dto.DayPrice;
import vn.botnhacviec.marketprice.dto.PriceTalk;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.service.MarketNewsService;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.PriceDialogue;
import vn.botnhacviec.marketprice.utils.PriceView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static vn.botnhacviec.marketprice.constants.PricePatterns.*;

/** Hỏi giá, so với hôm qua hoặc tuần trước. */
@Service
public class PriceQuestionDialogueImpl implements PriceDialogue {

    private static final String STOCK = "stock";

    private final MarketPriceService prices;
    private final FeatureContextService contexts;
    private final MarketNewsService market;

    public PriceQuestionDialogueImpl(MarketPriceService prices, FeatureContextService contexts, MarketNewsService market) {
        this.market = market;
        this.prices = prices;
        this.contexts = contexts;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, PriceTalk talk, String step) {
        if (talk != null) {
            var more = more(message, talk);
            if (more.isPresent()) return more;
        }
        if (STOCKS.matcher(message.folded()).matches()) return Optional.of(stocks());
        var pair = PriceItem.currencies(message.text());
        if (pair.size() > 1 && CROSS.matcher(message.folded()).matches()) return Optional.of(cross(message, pair.get(0), pair.get(1)));
        if (pair.size() == 1 && ALL_RATES.matcher(message.folded()).matches()) return Optional.of(quote(message, pair.getFirst()));
        if (ALL_RATES.matcher(message.folded()).matches()) return Optional.of(rates(message));
        Matcher ask = ASK.matcher(message.folded());
        if (!ask.matches()) return Optional.empty();
        String what = message.original(ask, ask.group(1) != null ? 1 : 2);
        var item = PriceItem.in(what).or(() -> ANY_GOLD.matcher(ChatLanguage.fold(what)).matches() ? Optional.of(PriceItem.SJC) : Optional.empty());
        // “phở bao nhiêu” không phải hỏi giá thị trường; tên phải ngắn và đúng là vàng, ngoại tệ, xăng
        return item.filter(i -> what.split(" ").length <= 5).map(i -> quote(message, i).with(ResultFields.NAME, i.kind() == PriceKind.FX ? null : what));
    }

    private FeatureResult stocks() {
        String text = market.stocks();
        return FeatureResult.of(PriceCodes.PRICE_QUERY).with(ResultFields.KIND, STOCK).say(text.isEmpty() ? PriceMessages.STOCKS_DOWN : text);
    }

    private FeatureResult query(PriceItem item) {
        return FeatureResult.of(PriceCodes.PRICE_QUERY).with(ResultFields.KIND, item.kind().code())
                .with(ResultFields.CODE, item.kind() == PriceKind.FX ? item.name() : null)
                .with(ResultFields.NAME, item.kind() == PriceKind.FX ? null : item.label());
    }

    private FeatureResult quote(FeatureMessage message, PriceItem item) {
        contexts.open(message.accountId(), FeatureKind.MARKET_PRICE, PriceConstants.PRICE_STEP, PriceTalk.of(item).encode());
        return query(item).say(prices.quote(item).map(q -> PriceView.quote(q, message.context().user().zone())).orElseGet(() -> missing(item)));
    }

    /** Tính qua tiền Việt vì bảng giá chỉ có từng loại so với đồng. */
    private FeatureResult cross(FeatureMessage message, PriceItem a, PriceItem b) {
        // “bao nhiêu euro cho một đô la”: hỏi euro theo đô la
        boolean flipped = AMOUNT_ASKED_FIRST.matcher(message.folded()).matches();
        PriceItem from = flipped ? b : a;
        PriceItem to = flipped ? a : b;
        var result = keep(message, from, FeatureResult.of(PriceCodes.PRICE_QUERY).with(ResultFields.KIND, PriceKind.FX.code())
                .with(ResultFields.CODE, from.name()));
        var x = prices.quote(from);
        var y = prices.quote(to);
        if (x.isEmpty() || y.isEmpty()) return result.say(PriceMessages.SOURCE_DOWN);
        BigDecimal rate = x.get().sell().divide(y.get().sell(), 4, RoundingMode.HALF_UP);
        return result.say(PriceMessages.CROSS.formatted(from.label(), PriceView.precise(rate), to.label(), PriceView.money(x.get().sell()),
                PriceView.money(y.get().sell())));
    }

    /** Hỏi tỷ giá mà không nói loại nào: đưa các ngoại tệ hay dùng. */
    private FeatureResult rates(FeatureMessage message) {
        contexts.open(message.accountId(), FeatureKind.MARKET_PRICE, PriceConstants.PRICE_STEP, PriceTalk.of(PriceItem.USD).encode());
        var quotes = Stream.of(PriceItem.USD, PriceItem.EUR, PriceItem.JPY, PriceItem.CNY, PriceItem.KRW).map(prices::quote).flatMap(Optional::stream).toList();
        var result = FeatureResult.of(PriceCodes.PRICE_QUERY).with(ResultFields.KIND, PriceKind.FX.code());
        if (quotes.isEmpty()) return result.say(PriceMessages.SOURCE_DOWN);
        String lines = quotes.stream().map(q -> PriceMessages.DAILY_LINE.formatted(PriceView.capital(q.item().label()),
                PriceView.money(q.buy()), PriceView.money(q.sell()), "")).collect(Collectors.joining());
        return result.say(PriceMessages.RATES.formatted(lines, quotes.getFirst().source(),
                PriceView.moment(quotes.getFirst().at(), message.context().user().zone())));
    }

    private String missing(PriceItem item) {
        if (prices.supported(item.kind())) return PriceMessages.SOURCE_DOWN;
        return item.kind() == PriceKind.FUEL ? PriceMessages.NO_SOURCE_FUEL : PriceMessages.NO_SOURCE_GOLD;
    }

    // ------------------------------------------------------------------ nói tiếp

    private Optional<FeatureResult> more(FeatureMessage message, PriceTalk talk) {
        String said = message.folded();
        PriceItem item = talk.item();
        LocalDate today = message.today();
        if (YESTERDAY.matcher(said).matches()) return Optional.of(yesterday(message, item, today.minusDays(1)));
        if (UP_OR_DOWN.matcher(said).matches()) return Optional.of(compare(message, item, today.minusDays(1)));
        if (LAST_WEEK.matcher(said).matches()) return Optional.of(compare(message, item, today.minusDays(PriceConstants.WEEK_DAYS))
                .with(ResultFields.WITH, "last_week"));
        if (HIGHEST.matcher(said).matches()) return Optional.of(highest(message, item));
        if (BUY_OR_SELL.matcher(said).matches()) return Optional.of(keep(message, item, FeatureResult.of(PriceCodes.PRICE_EXPLAIN).say(PriceMessages.EXPLAIN)));
        if (SOURCE.matcher(said).matches()) return Optional.of(keep(message, item, FeatureResult.of(PriceCodes.PRICE_EXPLAIN)
                .with(ResultFields.FIELD, "source").say(PriceMessages.SOURCE)));
        if (UPDATED.matcher(said).matches()) return Optional.of(keep(message, item, FeatureResult.of(PriceCodes.PRICE_EXPLAIN).with(ResultFields.FIELD, "time")
                .say(prices.quote(item).map(q -> PriceMessages.TIME.formatted(PriceView.moment(q.at(), message.context().user().zone())))
                        .orElseGet(() -> missing(item)))));
        if (ADVICE.matcher(said).matches()) return Optional.of(keep(message, item, FeatureResult.ask(PriceMessages.NO_ADVICE)));
        if (FORECAST.matcher(said).matches()) return Optional.of(keep(message, item, FeatureResult.ask(PriceMessages.NO_FORECAST)));
        if (CHART.matcher(said).matches()) return Optional.of(keep(message, item, FeatureResult.ask(PriceMessages.NO_CHART)));
        Matcher quantity = QUANTITY.matcher(said);
        if (quantity.matches()) return Optional.of(quantity(message, item.kind() == PriceKind.GOLD ? item : PriceItem.SJC, quantity));
        Matcher other = MORE.matcher(said);
        if (!other.matches() || talk.amount() != null || HAS_DIGIT.matcher(other.group(1)).matches()
                && !NAME_WITH_NUMBER.matcher(other.group(1)).matches() || other.group(1).split(" ").length > 4) return Optional.empty();
        return PriceItem.in(message.original(other, 1))
                .map(i -> quote(message, i).with(ResultFields.NAME, i.kind() == PriceKind.FX ? null : message.original(other, 1)));
    }

    private FeatureResult keep(FeatureMessage message, PriceItem item, FeatureResult result) {
        contexts.open(message.accountId(), FeatureKind.MARKET_PRICE, PriceConstants.PRICE_STEP, PriceTalk.of(item).encode());
        return result;
    }

    private FeatureResult yesterday(FeatureMessage message, PriceItem item, LocalDate day) {
        String text = prices.on(item, day).map(d -> PriceMessages.YESTERDAY.formatted(PriceView.capital(item.label()),
                PriceView.DAY.format(day), PriceView.money(d.buy()), PriceView.money(d.sell())))
                .orElseGet(() -> noHistory(item));
        return keep(message, item, query(item).with(ResultFields.DATE, "yesterday").say(text));
    }

    private String noHistory(PriceItem item) {
        return prices.quote(item).map(q -> PriceMessages.NO_HISTORY.formatted(item.label(), PriceView.money(q.sell()))).orElseGet(() -> missing(item));
    }

    private FeatureResult compare(FeatureMessage message, PriceItem item, LocalDate day) {
        var before = prices.on(item, day);
        var now = prices.quote(item);
        String text = now.isEmpty() || before.isEmpty() ? noHistory(item)
                : PriceMessages.COMPARE.formatted(PriceView.capital(item.label()), PriceView.money(now.get().sell()),
                PriceView.change(now.get().sell(), before.get().sell()), PriceView.DAY.format(day), PriceView.money(before.get().sell()));
        return keep(message, item, FeatureResult.of(PriceCodes.PRICE_COMPARE).say(text));
    }

    private FeatureResult highest(FeatureMessage message, PriceItem item) {
        prices.quote(item);
        String text = prices.since(item, message.today().minusDays(PriceConstants.WEEK_DAYS - 1L)).stream().max(Comparator.comparing(DayPrice::sell))
                .map(d -> PriceMessages.HIGHEST.formatted(PriceView.capital(item.label()), PriceView.money(d.sell()),
                        PriceView.DAY.format(d.day()))).orElseGet(() -> missing(item));
        return keep(message, item, FeatureResult.of(PriceCodes.PRICE_COMPARE).with(ResultFields.FIELD, "max").with(ResultFields.RANGE, "week").say(text));
    }

    /** Giá vàng niêm yết theo lượng; một lượng, còn gọi là cây, bằng 10 chỉ. */
    private FeatureResult quantity(FeatureMessage message, PriceItem item, Matcher said) {
        BigDecimal count = switch (said.group(1)) {
            case PriceWords.MOT -> BigDecimal.ONE;
            case PriceWords.HAI -> BigDecimal.TWO;
            case PriceWords.BA -> new BigDecimal(3);
            case PriceWords.NAM -> new BigDecimal(5);
            case PriceWords.NUA -> new BigDecimal("0.5");
            default -> new BigDecimal(said.group(1));
        };
        BigDecimal taels = said.group(2).equals(PriceWords.CHI)
                ? count.divide(BigDecimal.valueOf(PriceConstants.TAELS_TO_MACE), 4, RoundingMode.HALF_UP) : count;
        String quantity = message.original(said, 1) + " " + message.original(said, 2);
        Optional<Quote> q = prices.quote(item);
        return keep(message, item, FeatureResult.of(PriceCodes.PRICE_CALCULATE).with(ResultFields.QUANTITY, quantity)
                .say(q.map(x -> PriceMessages.CALCULATE.formatted(quantity, item.label(), PriceView.money(x.sell().multiply(taels))))
                        .orElseGet(() -> missing(item))));
    }
}
