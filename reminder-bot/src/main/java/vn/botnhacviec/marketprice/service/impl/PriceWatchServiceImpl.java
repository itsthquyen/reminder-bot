package vn.botnhacviec.marketprice.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.domain.PriceWatch;
import vn.botnhacviec.marketprice.domain.PriceWatchSetting;
import vn.botnhacviec.marketprice.dto.PriceTalk;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.repository.PriceWatchRepository;
import vn.botnhacviec.marketprice.repository.PriceWatchSettingRepository;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.PriceWatchService;
import vn.botnhacviec.marketprice.utils.PriceView;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@Transactional
public class PriceWatchServiceImpl implements PriceWatchService {

    private final PriceWatchRepository watches;
    private final PriceWatchSettingRepository settings;
    private final MarketPriceService prices;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;

    public PriceWatchServiceImpl(PriceWatchRepository watches, PriceWatchSettingRepository settings, MarketPriceService prices,
                                 UserNotificationService notifications, AppUserRepository users, TimeProvider time) {
        this.watches = watches;
        this.settings = settings;
        this.prices = prices;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
    }

    @Override
    public List<PriceWatch> all(long userId) {
        return watches.findByUserIdOrderById(userId);
    }

    @Override
    public Optional<PriceWatch> change(long userId, PriceItem item, Consumer<PriceWatch> change) {
        var all = all(userId);
        var known = all.stream().filter(w -> w.getItem() == item).findFirst();
        if (known.isEmpty() && all.size() >= PriceConstants.MAX_WATCHES) return Optional.empty();
        var watch = known.orElseGet(() -> new PriceWatch(userId, item, time.now().getEpochSecond()));
        change.accept(watch);
        return Optional.of(watches.save(watch));
    }

    @Override
    public void remove(PriceWatch watch) {
        watches.delete(watch);
    }

    @Override
    public void clear(long userId) {
        watches.deleteByUserId(userId);
    }

    @Override
    public PriceWatchSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new PriceWatchSetting(userId));
    }

    @Override
    public PriceWatchSetting changeSetting(long userId, Consumer<PriceWatchSetting> change) {
        var setting = setting(userId);
        change.accept(setting);
        return settings.save(setting);
    }

    @Override
    public int sendDue() {
        int sent = 0;
        var byUser = watches.findAll().stream().collect(Collectors.groupingBy(PriceWatch::getUserId));
        for (var entry : byUser.entrySet()) {
            var user = users.findById(entry.getKey());
            if (user.isEmpty()) continue;
            for (var watch : entry.getValue()) if (alert(watch)) sent++;
            if (daily(user.get(), entry.getValue())) sent++;
        }
        return sent;
    }

    private boolean alert(PriceWatch watch) {
        if (watch.getAbove() == null && watch.getBelow() == null) return false;
        var quote = prices.quote(watch.getItem());
        if (quote.isEmpty()) return false;
        BigDecimal price = quote.get().sell();
        String side = watch.side(price);
        if (java.util.Objects.equals(side, watch.getLastSide())) return false;
        watch.setLastSide(side);
        watches.save(watch);
        if (side == null) return false;
        boolean low = side.equals(PriceWatch.BELOW);
        BigDecimal limit = low ? watch.getBelow() : watch.getAbove();
        if (watch.isOnceOnly()) {
            watch.setAbove(null);
            watch.setBelow(null);
            if (!watch.isDaily()) watches.delete(watch);
        }
        return notifications.send(watch.getUserId(), OutgoingMessage.of((low ? PriceMessages.FIRED_BELOW : PriceMessages.FIRED_ABOVE)
                .formatted(PriceView.capital(watch.getItem().label()), PriceView.money(price), PriceView.money(limit))),
                        FeatureKind.MARKET_PRICE, PriceConstants.PRICE_STEP, PriceTalk.of(watch.getItem()).encode());
    }

    private boolean daily(AppUser user, List<PriceWatch> all) {
        var wanted = all.stream().filter(PriceWatch::isDaily).toList();
        var setting = setting(user.getId());
        LocalDateTime now = time.nowIn(user.zone());
        LocalDateTime due = now.toLocalDate().atTime(setting.getSendAt());
        boolean weekend = now.getDayOfWeek().getValue() > DayOfWeek.FRIDAY.getValue();
        if (wanted.isEmpty() || setting.isWeekdaysOnly() && weekend || now.toLocalDate().equals(setting.getLastSentOn())
                || now.isBefore(due) || now.isAfter(due.plusMinutes(PriceConstants.SEND_WINDOW_MINUTES))) return false;
        var quotes = wanted.stream().map(w -> prices.quote(w.getItem())).flatMap(Optional::stream).filter(q -> !setting.isBigOnly() || big(q, now)).toList();
        changeSetting(user.getId(), s -> s.setLastSentOn(now.toLocalDate()));
        if (quotes.isEmpty()) return false;
        String lines = quotes.stream().map(q -> PriceMessages.DAILY_LINE.formatted(PriceView.capital(q.item().label()),
                PriceView.money(q.buy()), PriceView.money(q.sell()), changed(q, now))).collect(Collectors.joining());
        return notifications.send(user.getId(), OutgoingMessage.of(PriceMessages.DAILY.formatted(lines, quotes.stream().map(Quote::source)
                .distinct().collect(Collectors.joining(", ")),
                PriceView.moment(quotes.getFirst().at(), user.zone()))), FeatureKind.MARKET_PRICE, PriceConstants.PRICE_STEP,
                        PriceTalk.of(quotes.getFirst().item()).encode());
    }

    private String changed(Quote q, LocalDateTime now) {
        return prices.on(q.item(), now.toLocalDate().minusDays(1))
                .map(d -> PriceMessages.DAILY_CHANGE.formatted(PriceView.change(q.sell(), d.sell()))).orElse("");
    }

    private boolean big(Quote q, LocalDateTime now) {
        return prices.on(q.item(), now.toLocalDate().minusDays(1)).map(d -> q.sell().subtract(d.sell()).abs().multiply(BigDecimal.valueOf(100))
                .divide(d.sell(), 4, RoundingMode.HALF_UP).doubleValue() >= PriceConstants.BIG_CHANGE_PERCENT).orElse(false);
    }
}
