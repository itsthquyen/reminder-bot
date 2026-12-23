package vn.botnhacviec.support;

import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.service.MarketPriceSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Nguồn giá dựng sẵn để test không gọi ra mạng. */
public class FakePrices implements MarketPriceSource {

    private final PriceKind kind;
    private final MutableClock clock;
    /** Giá bán; giá mua thấp hơn 1%. */
    public final Map<PriceItem, BigDecimal> sell = new ConcurrentHashMap<>();
    public volatile boolean broken;

    public FakePrices(PriceKind kind, MutableClock clock) {
        this.kind = kind;
        this.clock = clock;
        Arrays.stream(PriceItem.values()).filter(i -> i.kind() == kind).forEach(i -> sell.put(i, new BigDecimal(kind == PriceKind.GOLD ? 151_000_000 : kind == PriceKind.FUEL ? 21_000 : 26_300)));
    }

    @Override
    public PriceKind kind() {
        return kind;
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public List<Quote> read() {
        if (broken) throw new IllegalStateException("nguồn giả đang lỗi");
        return sell.entrySet().stream().map(e -> new Quote(e.getKey(), e.getValue().multiply(new BigDecimal("0.99")), e.getValue(), clock.instant(), "nguồn thử")).toList();
    }
}
