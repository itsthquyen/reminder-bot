package vn.botnhacviec.marketprice.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.constants.WhenPatterns;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.marketprice.constants.PriceCodes;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.constants.PriceWords;
import vn.botnhacviec.marketprice.domain.PriceWatch;
import vn.botnhacviec.marketprice.domain.PriceWatchSetting;
import vn.botnhacviec.marketprice.dto.PriceTalk;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.PriceDialogue;
import vn.botnhacviec.marketprice.service.PriceWatchService;
import vn.botnhacviec.marketprice.utils.PriceView;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.marketprice.constants.PricePatterns.*;

/** Theo dõi giá: gửi mỗi sáng, báo khi vượt mức. */
@Service
public class PriceWatchDialogueImpl implements PriceDialogue {

    private final PriceWatchService watches;
    private final MarketPriceService prices;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public PriceWatchDialogueImpl(PriceWatchService watches, MarketPriceService prices, FeatureContextService contexts, WhenReader when) {
        this.watches = watches;
        this.prices = prices;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, PriceTalk talk, String step) {
        var started = start(message);
        if (started.isPresent() || talk == null) return started;
        return level(message, talk.item()).or(() -> list(message, talk.item())).or(() -> settings(message, talk.item()));
    }

    private void open(FeatureMessage message, PriceItem item) {
        contexts.open(message.accountId(), FeatureKind.MARKET_PRICE, PriceConstants.WATCH_STEP, PriceTalk.of(item).encode());
    }

    private static Optional<PriceItem> item(String text) {
        return PriceItem.in(text).or(() -> ANY_GOLD.matcher(ChatLanguage.fold(text)).matches() ? Optional.of(PriceItem.SJC) : Optional.empty());
    }

    private Optional<FeatureResult> start(FeatureMessage message) {
        Matcher daily = WATCH_DAILY.matcher(message.folded());
        if (daily.matches()) {
            int g = daily.group(1) != null ? 1 : daily.group(2) != null ? 2 : 3;
            return item(message.original(daily, g)).map(i -> daily(message, i));
        }
        Matcher change = WATCH_CHANGE.matcher(message.folded());
        if (!change.matches()) return Optional.empty();
        boolean down = change.group(2).equals(PriceWords.GIAM) || change.group(2).equals(PriceWords.XUONG);
        return item(message.original(change, 1)).map(i -> {
            var now = prices.quote(i).map(Quote::sell);
            return now.isEmpty() ? watch(message, i, w -> { }, missing(i)) : alert(message, i, now.get(), down).as(PriceCodes.PRICE_WATCH_ADD);
        });
    }

    private String missing(PriceItem item) {
        if (prices.supported(item.kind())) return PriceMessages.SOURCE_DOWN;
        return item.kind() == PriceKind.FUEL ? PriceMessages.NO_SOURCE_FUEL : PriceMessages.NO_SOURCE_GOLD;
    }

    private FeatureResult watch(FeatureMessage message, PriceItem item, Consumer<PriceWatch> change, String text) {
        var saved = watches.change(message.userId(), item, change);
        open(message, item);
        return FeatureResult.of(PriceCodes.PRICE_WATCH_ADD).with(ResultFields.KIND, item.kind().code()).with(ResultFields.CODE, item.name())
                .say(saved.isEmpty() ? PriceMessages.LIMIT.formatted(PriceConstants.MAX_WATCHES) : text);
    }

    private FeatureResult daily(FeatureMessage message, PriceItem item) {
        String note = prices.supported(item.kind()) ? "" : "\n" + missing(item);
        var result = watch(message, item, w -> w.setDaily(true), "");
        return result.reply().text().isEmpty() ? result.say(describe(message) + note) : result;
    }

    private String describe(FeatureMessage message) {
        var s = watches.setting(message.userId());
        String names = watches.all(message.userId()).stream().filter(PriceWatch::isDaily).map(w -> w.getItem().label()).collect(Collectors.joining(", "));
        return PriceMessages.WATCHING.formatted(VnFormat.time(s.getSendAt()), names, (s.isWeekdaysOnly() ? PriceMessages.WEEKDAYS : "")
                + (s.isBigOnly() ? PriceMessages.BIG_ONLY : ""));
    }

    // ------------------------------------------------------------------ mức báo

    private Optional<FeatureResult> level(FeatureMessage message, PriceItem item) {
        Matcher below = BELOW.matcher(message.folded());
        Matcher above = ABOVE.matcher(message.folded());
        var price = MoneyWordsReader.first(message.text());
        if (price.isEmpty()) return Optional.empty();
        if (below.matches() || above.matches()) return Optional.of(alert(message, fitting(item, price.getAsLong()),
                BigDecimal.valueOf(price.getAsLong()), below.matches()));
        var current = watches.all(message.userId()).stream().filter(w -> w.getItem() == item && (w.getAbove() != null || w.getBelow() != null)).findFirst();
        return OTHER_LEVEL.matcher(message.folded()).matches() && current.isPresent()
                ? Optional.of(alert(message, item, BigDecimal.valueOf(price.getAsLong()), current.get().getBelow() != null))
                : Optional.empty();
    }

    /** “dưới 150 triệu” chỉ có thể là vàng, “trên 27 nghìn” chỉ có thể là ngoại tệ, dù vừa nói về thứ khác. */
    private static PriceItem fitting(PriceItem item, long price) {
        if (item.kind() == PriceKind.FX && price >= PriceConstants.GOLD_FROM) return PriceItem.SJC;
        return item.kind() == PriceKind.GOLD && price < PriceConstants.GOLD_FROM ? PriceItem.USD : item;
    }

    private FeatureResult alert(FeatureMessage message, PriceItem item, BigDecimal price, boolean below) {
        var saved = watches.change(message.userId(), item, w -> {
            w.setBelow(below ? price : null);
            w.setAbove(below ? null : price);
            w.setLastSide(null);
        });
        open(message, item);
        var result = FeatureResult.of(PriceCodes.PRICE_ALERT_SET).with(ResultFields.KIND, item.kind().code())
                .with(below ? "below" : "above", price.stripTrailingZeros().toPlainString());
        if (saved.isEmpty()) return result.say(PriceMessages.LIMIT.formatted(PriceConstants.MAX_WATCHES));
        String text = (below ? PriceMessages.ALERT_BELOW : PriceMessages.ALERT_ABOVE)
                .formatted(PriceView.capital(item.label()), PriceView.money(price), saved.get().isOnceOnly() ? PriceMessages.ONCE : "");
        return result.say(prices.supported(item.kind()) ? text : text + "\n" + missing(item));
    }

    // ------------------------------------------------------------------ danh sách

    private Optional<FeatureResult> list(FeatureMessage message, PriceItem item) {
        String said = message.folded();
        if (WATCH_LIST.matcher(said).matches()) return Optional.of(show(message, item));
        if (WATCH_OFF.matcher(said).matches()) {
            watches.clear(message.userId());
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(PriceCodes.PRICE_WATCH_OFF).say(PriceMessages.WATCH_OFF));
        }
        Matcher more = WATCH_MORE.matcher(said);
        if (more.matches()) return item(message.original(more, 1)).map(i -> daily(message, i));
        Matcher less = WATCH_LESS.matcher(said);
        var removed = less.matches() ? item(message.original(less, 1)) : Optional.<PriceItem>empty();
        if (removed.isEmpty()) return Optional.empty();
        // “bỏ vàng ra” là bỏ mọi loại vàng
        boolean anyGold = ANY_GOLD.matcher(less.group(1)).matches();
        watches.all(message.userId()).stream().filter(w -> anyGold ? w.getItem().kind() == PriceKind.GOLD : w.getItem() == removed.get())
                .forEach(watches::remove);
        open(message, item);
        return Optional.of(FeatureResult.of(PriceCodes.PRICE_WATCH_REMOVE).with(ResultFields.KIND, removed.get().kind().code())
                .say(PriceMessages.WATCH_REMOVED.formatted(message.original(less, 1))));
    }

    private FeatureResult show(FeatureMessage message, PriceItem item) {
        open(message, item);
        var all = watches.all(message.userId());
        return FeatureResult.of(PriceCodes.PRICE_WATCH_LIST)
                .say(all.isEmpty() ? PriceMessages.WATCH_NONE
                : PriceMessages.WATCH_LIST.formatted(all.stream()
                .map(w -> PriceMessages.WATCH_LINE.formatted(PriceView.capital(w.getItem().label()),
                w.isDaily() ? PriceMessages.LINE_DAILY : "", w.getBelow() == null ? "" : PriceMessages.LINE_BELOW.formatted(PriceView.money(w.getBelow())),
                w.getAbove() == null ? "" : PriceMessages.LINE_ABOVE.formatted(PriceView.money(w.getAbove())))).collect(Collectors.joining())));
    }

    // ------------------------------------------------------------------ lựa chọn

    private Optional<FeatureResult> settings(FeatureMessage message, PriceItem item) {
        String said = message.folded();
        if (ONCE.matcher(said).matches()) {
            watches.change(message.userId(), item, w -> w.setOnceOnly(true));
            return Optional.of(show(message, item).as(PriceCodes.PRICE_ALERT_SET).with(ResultFields.ONCE, true));
        }
        if (BIG_ONLY.matcher(said).matches()) return Optional.of(set(message, item, s -> s.setBigOnly(true)).with(ResultFields.MIN_CHANGE, true));
        if (NO_WEEKEND.matcher(said).matches()) return Optional.of(set(message, item, s -> s.setWeekdaysOnly(true)).with(ResultFields.WEEKDAYS, true));
        if (!WhenPatterns.CLOCK.matcher(said).find()) return Optional.empty();
        return when.time(message.text(), message.now()).map(at -> set(message, item, s -> s.setSendAt(at)).with(ResultFields.TIME, at));
    }

    private FeatureResult set(FeatureMessage message, PriceItem item, Consumer<PriceWatchSetting> change) {
        watches.changeSetting(message.userId(), change);
        open(message, item);
        return FeatureResult.of(PriceCodes.PRICE_WATCH_SET).say(describe(message));
    }
}
