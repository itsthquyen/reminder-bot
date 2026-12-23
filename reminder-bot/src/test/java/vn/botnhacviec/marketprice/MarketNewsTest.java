package vn.botnhacviec.marketprice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PricePatterns;
import vn.botnhacviec.marketprice.dto.DayPrice;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.service.MarketPriceService;
import vn.botnhacviec.marketprice.service.impl.MarketNewsServiceImpl;
import vn.botnhacviec.marketprice.service.impl.PnjGoldSourceImpl;
import vn.botnhacviec.marketprice.service.impl.VnDirectStockIndexServiceImpl;
import vn.botnhacviec.support.MutableClock;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketNewsTest {

    private static final Instant SEVEN = Instant.parse("2026-12-24T00:00:00Z");
    private static final Map<String, Object> GOLD = Map.of("updateDate", "23/12/2026 09:05:31", "data", List.of(Map.of("masp", "SJC", "giamua", 13050, "giaban", 13450), Map.of("masp", "N24K", "giamua", 12450, "giaban", 12900),
            Map.of("masp", "RAW_9999", "giamua", 11750, "giaban", "")));
    private static final Map<String, Object> STOCKS = Map.of("data", List.of(
            Map.of("code", "VNINDEX", "date", "2026-12-22", "close", 1619.59, "change", 0.93, "pctChange", 0.057, "accumulatedVal", 1.4559E13, "advances", 138.0, "declines", 156.0),
            Map.of("code", "VNINDEX", "date", "2026-12-23", "close", 1605.59, "change", -14.0, "pctChange", -0.8644, "accumulatedVal", 1.084581639528E13, "advances", 87.0, "declines", 209.0),
            Map.of("code", "HNX", "date", "2026-12-23", "close", 245.72, "change", 1.48, "pctChange", 0.606, "accumulatedVal", 6.068E11, "advances", 45.0, "declines", 74.0)));

    @Test
    void pnjPricesAreTurnedIntoDongPerTael() {
        var quotes = PnjGoldSourceImpl.parse(GOLD, SEVEN);
        assertThat(quotes).extracting(Quote::item).containsExactly(PriceItem.SJC, PriceItem.RING);
        assertThat(quotes.getFirst().buy()).isEqualByComparingTo("130500000");
        assertThat(quotes.getFirst().sell()).isEqualByComparingTo("134500000");
        assertThat(quotes.getFirst().at()).isEqualTo(Instant.parse("2026-12-23T02:05:31Z"));
    }

    @Test
    void brokenGoldDataIsRefused() {
        assertThatThrownBy(() -> PnjGoldSourceImpl.parse(Map.of("data", List.of()), SEVEN)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void onlyTheLatestSessionIsUsed() {
        var all = VnDirectStockIndexServiceImpl.parse(STOCKS);
        assertThat(all).hasSize(2);
        assertThat(all.getFirst().day()).isEqualTo(LocalDate.of(2026, 12, 23));
        assertThat(VnDirectStockIndexServiceImpl.parse(null)).isEmpty();
    }

    private static MarketPriceService prices() {
        return new MarketPriceService() {
            @Override
            public boolean supported(PriceKind kind) {
                return true;
            }

            @Override
            public Optional<Quote> quote(PriceItem item) {
                return PnjGoldSourceImpl.parse(GOLD, SEVEN).stream().filter(q -> q.item() == item).findFirst();
            }

            @Override
            public Optional<DayPrice> on(PriceItem item, LocalDate day) {
                return Optional.empty();
            }

            @Override
            public List<DayPrice> since(PriceItem item, LocalDate from) {
                return List.of();
            }
        };
    }

    @Test
    void theMorningPartReadsWell() {
        var time = new TimeProvider(new MutableClock(SEVEN));
        String text = new MarketNewsServiceImpl(prices(), () -> VnDirectStockIndexServiceImpl.parse(STOCKS), time, true).morning(ZoneId.of("Asia/Ho_Chi_Minh"));
        assertThat(text).contains("Giá vàng (PNJ, cập nhật 09:05 23/12", "Vàng SJC: mua 130.500.000 đ, bán 134.500.000 đ", "phiên 23/12/2026",
                "VN-Index: 1.605,59 giảm 14 (0,86%) · 87 mã tăng, 209 mã giảm · 10.846 tỷ đ", "HNX-Index: 245,72 tăng 1,48 (0,61%)");
        assertThat(new MarketNewsServiceImpl(prices(), List::of, time, false).morning(ZoneId.of("Asia/Ho_Chi_Minh"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"chứng khoán hôm nay", "vnindex bao nhiêu", "VN-Index hôm nay thế nào", "thị trường chứng khoán ra sao", "chứng khoán", "xem chứng khoán hôm nay"})
    void askingAboutStocks(String text) {
        assertThat(PricePatterns.STOCKS.matcher(ChatLanguage.fold(text)).matches()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tin chứng khoán hôm nay", "mua cổ phiếu hết 5tr", "nhắc mình xem chứng khoán 9h", "bán cổ phiếu FPT"})
    void otherSentencesAreLeftAlone(String text) {
        assertThat(PricePatterns.STOCKS.matcher(ChatLanguage.fold(text)).matches()).isFalse();
    }
}
