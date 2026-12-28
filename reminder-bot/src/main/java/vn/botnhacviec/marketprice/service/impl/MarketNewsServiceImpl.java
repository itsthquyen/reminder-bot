package vn.botnhacviec.marketprice.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.dto.StockIndex;
import vn.botnhacviec.marketprice.service.MarketNewsService;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.StockIndexService;
import vn.botnhacviec.marketprice.utils.PriceView;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class MarketNewsServiceImpl implements MarketNewsService {

    private final MarketPriceService prices;
    private final StockIndexService stocks;
    private final TimeProvider time;
    private final boolean enabled;

    public MarketNewsServiceImpl(MarketPriceService prices, StockIndexService stocks, TimeProvider time, @Value("${app.daily.enabled:true}") boolean enabled) {
        this.prices = prices;
        this.stocks = stocks;
        this.time = time;
        this.enabled = enabled;
    }

    @Override
    public String morning(ZoneId zone) {
        if (!enabled) return "";
        return Stream.of(gold(zone), dollar(), stocks()).filter(s -> !s.isEmpty()).collect(Collectors.joining("\n\n"));
    }

    private String gold(ZoneId zone) {
        var gold = Stream.of(PriceItem.SJC, PriceItem.RING).map(prices::quote).flatMap(Optional::stream).toList();
        if (gold.isEmpty()) return "";
        return PriceMessages.MORNING_GOLD.formatted(gold.getFirst().source(), PriceView.moment(gold.getFirst().at(), zone))
                + gold.stream().map(q -> PriceMessages.MORNING_LINE.formatted(PriceView.capital(q.item().label()),
                        PriceView.money(q.buy()), PriceView.money(q.sell()), change(q))).collect(Collectors.joining());
    }

    private String dollar() {
        return prices.quote(PriceItem.USD).map(q -> PriceMessages.MORNING_DOLLAR.formatted(PriceView.money(q.buy()),
                PriceView.money(q.sell()), change(q))).orElse("");
    }

    private String change(Quote q) {
        return prices.on(q.item(), LocalDate.ofInstant(time.now(), PriceConstants.VIETNAM).minusDays(1))
                .map(d -> PriceMessages.MORNING_CHANGE.formatted(PriceView.change(q.sell(), d.sell()))).orElse("");
    }

    @Override
    public String stocks() {
        var all = stocks.latest();
        if (all.isEmpty()) return "";
        return PriceMessages.STOCKS.formatted(PriceView.DAY.format(all.getFirst().day())) + all.stream().map(MarketNewsServiceImpl::line)
                .collect(Collectors.joining());
    }

    private static String line(StockIndex i) {
        String arrow = i.change().signum() > 0 ? PriceMessages.RISING : i.change().signum() < 0 ? PriceMessages.FALLING : PriceMessages.FLAT;
        return PriceMessages.STOCK_LINE.formatted(i.label(), PriceView.number(i.close()), arrow, PriceView.number(i.change().abs()),
                PriceView.number(i.percent().abs()), i.up(), i.down(),
                PriceView.number(i.traded().movePointLeft(PriceConstants.BILLION_DIGITS).setScale(0, java.math.RoundingMode.HALF_UP)));
    }
}
