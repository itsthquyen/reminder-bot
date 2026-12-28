package vn.botnhacviec.marketprice.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.dto.DayPrice;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.repository.PriceHistoryRepository;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.MarketPriceSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class MarketPriceServiceImpl implements MarketPriceService {

    private static final Logger log = LoggerFactory.getLogger(MarketPriceServiceImpl.class);
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    /** quotes rỗng nghĩa là nguồn vừa lỗi. */
    private record Cached(List<Quote> quotes, Instant from, Instant until) {

        /** Đồng hồ máy bị chỉnh lùi thì cũng đọc lại. */
        boolean fresh(Instant now) {
            return !now.isBefore(from) && now.isBefore(until);
        }
    }

    private final List<MarketPriceSource> sources;
    private final PriceHistoryRepository history;
    private final TimeProvider time;
    private final Map<PriceKind, Cached> cache = new EnumMap<>(PriceKind.class);

    public MarketPriceServiceImpl(List<MarketPriceSource> sources, PriceHistoryRepository history, TimeProvider time) {
        this.sources = sources;
        this.history = history;
        this.time = time;
    }

    private Optional<MarketPriceSource> source(PriceKind kind) {
        return sources.stream().filter(s -> s.kind() == kind && s.ready()).findFirst();
    }

    @Override
    public boolean supported(PriceKind kind) {
        return source(kind).isPresent();
    }

    @Override
    public synchronized Optional<Quote> quote(PriceItem item) {
        var source = source(item.kind());
        if (source.isEmpty()) return Optional.empty();
        var hit = cache.get(item.kind());
        if (hit == null || !hit.fresh(time.now())) {
            hit = read(source.get());
            cache.put(item.kind(), hit);
        }
        return hit.quotes().stream().filter(q -> q.item() == item).findFirst();
    }

    private Cached read(MarketPriceSource source) {
        try {
            LocalDate today = LocalDate.ofInstant(time.now(), VIETNAM);
            var quotes = source.read().stream().filter(q -> sane(q, today)).toList();
            quotes.forEach(q -> history.save(q.item().name(), today, q.buy(), q.sell()));
            return new Cached(quotes, time.now(), time.now().plus(PriceConstants.CACHE));
        } catch (RuntimeException e) {
            log.warn("Nguồn giá {} lỗi: {}", source.kind(), e.getMessage());
            return new Cached(List.of(), time.now(), time.now().plus(PriceConstants.RETRY));
        }
    }

    /** Giá âm, mua cao hơn bán, hoặc nhảy quá xa so với tuần qua thì bỏ, thà không có còn hơn báo sai. */
    private boolean sane(Quote q, LocalDate today) {
        if (q.buy().signum() <= 0 || q.sell().compareTo(q.buy()) < 0) return false;
        var before = history.find(q.item().name(), today.minusDays(PriceConstants.WEEK_DAYS), today.minusDays(1));
        if (before.isEmpty()) return true;
        BigDecimal last = before.getLast().sell();
        boolean ok = q.sell().subtract(last).abs().multiply(BigDecimal.valueOf(100)).divide(last, 2, RoundingMode.HALF_UP)
                .intValue() <= PriceConstants.SUSPICIOUS_PERCENT;
        if (!ok) log.warn("Bỏ giá {} vì lệch quá xa so với lần trước", q.item());
        return ok;
    }

    @Override
    public Optional<DayPrice> on(PriceItem item, LocalDate day) {
        return history.find(item.name(), day, day).stream().findFirst();
    }

    @Override
    public List<DayPrice> since(PriceItem item, LocalDate from) {
        return history.find(item.name(), from, LocalDate.ofInstant(time.now(), VIETNAM));
    }
}
