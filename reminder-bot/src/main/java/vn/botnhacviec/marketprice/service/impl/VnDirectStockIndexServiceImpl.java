package vn.botnhacviec.marketprice.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.StockIndexCode;
import vn.botnhacviec.marketprice.dto.StockIndex;
import vn.botnhacviec.marketprice.service.StockIndexService;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Bảng chỉ số công khai của VNDirect, không cần khóa. Hỏi tối đa nửa tiếng một lần. */
@Service
public class VnDirectStockIndexServiceImpl implements StockIndexService {

    private static final Logger log = LoggerFactory.getLogger(VnDirectStockIndexServiceImpl.class);
    private static final String QUERY = "?q=code:{codes}~date:gte:{from}&size=60&sort=date";

    private final RestClient http;
    private final TimeProvider time;
    private final String url;
    private List<StockIndex> latest = List.of();
    private Instant until = Instant.EPOCH;

    public VnDirectStockIndexServiceImpl(RestClient.Builder builder, TimeProvider time,
            @Value("${app.prices.stock-url:https://api-finfo.vndirect.com.vn/v4/vnmarket_prices}") String url) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(PriceConstants.CONNECT_TIMEOUT).build());
        factory.setReadTimeout(PriceConstants.READ_TIMEOUT);
        this.http = builder.clone().requestFactory(factory).build();
        this.time = time;
        this.url = url;
    }

    @Override
    public synchronized List<StockIndex> latest() {
        if (url.isBlank() || time.now().isBefore(until)) return latest;
        try {
            // Nghỉ Tết có thể hơn một tuần không có phiên nào
            var from = LocalDate.ofInstant(time.now(), PriceConstants.VIETNAM).minusDays(PriceConstants.LONGEST_MARKET_BREAK_DAYS);
            String codes = Arrays.stream(StockIndexCode.values()).map(Enum::name).collect(Collectors.joining(","));
            latest = parse(http.get().uri(url + QUERY, codes, from).retrieve().body(new ParameterizedTypeReference<>() {
            }));
            until = time.now().plus(PriceConstants.CACHE);
        } catch (RuntimeException e) {
            log.warn("Nguồn chứng khoán lỗi: {}", e.getClass().getSimpleName());
            latest = List.of();
            until = time.now().plus(PriceConstants.RETRY);
        }
        return latest;
    }

    /** Tách riêng để kiểm tra được với dữ liệu hỏng. */
    public static List<StockIndex> parse(Map<String, Object> body) {
        if (body == null || !(body.get("data") instanceof List<?> rows)) return List.of();
        return Arrays.stream(StockIndexCode.values()).map(code -> rows.stream().filter(Map.class::isInstance).map(r -> (Map<?, ?>) r)
                .filter(r -> code.name().equals(r.get("code"))).map(r -> read(code, r)).max(Comparator.comparing(StockIndex::day))
                        .orElse(null)).filter(Objects::nonNull).toList();
    }

    private static StockIndex read(StockIndexCode code, Map<?, ?> row) {
        return new StockIndex(code.label(), LocalDate.parse(row.get("date").toString()), number(row.get("close")),
                number(row.get("change")), number(row.get("pctChange")), number(row.get("accumulatedVal")),
                number(row.get("advances")).intValue(), number(row.get("declines")).intValue());
    }

    private static BigDecimal number(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }
}
