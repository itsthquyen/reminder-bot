package vn.botnhacviec.marketprice.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.annotation.Order;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.service.MarketPriceSource;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Bảng giá trên trang PNJ: vàng miếng SJC và nhẫn trơn, không cần khóa. Dùng khi chủ bot chưa có khóa VNAppMob. */
@Service
@Order(PnjGoldSourceImpl.AFTER_KEYED_SOURCES)
public class PnjGoldSourceImpl implements MarketPriceSource {

    public static final int AFTER_KEYED_SOURCES = Integer.MAX_VALUE;
    private static final Map<String, PriceItem> ITEMS = Map.of("SJC", PriceItem.SJC, "N24K", PriceItem.RING);

    private final RestClient http;
    private final TimeProvider time;
    private final String url;

    public PnjGoldSourceImpl(RestClient.Builder builder, TimeProvider time,
            @Value("${app.prices.pnj-url:https://edge-api.pnj.io/ecom-frontend/v1/get-gold-price?zone=00}") String url) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(PriceConstants.CONNECT_TIMEOUT).build());
        factory.setReadTimeout(PriceConstants.READ_TIMEOUT);
        this.http = builder.clone().requestFactory(factory).build();
        this.time = time;
        this.url = url;
    }

    @Override
    public PriceKind kind() {
        return PriceKind.GOLD;
    }

    @Override
    public boolean ready() {
        return !url.isBlank();
    }

    @Override
    public List<Quote> read() {
        return parse(http.get().uri(url).retrieve().body(new ParameterizedTypeReference<>() {
        }), time.now());
    }

    /** PNJ ghi nghìn đồng mỗi chỉ; bot tính theo đồng mỗi lượng. */
    public static List<Quote> parse(Map<String, Object> body, Instant now) {
        var out = new ArrayList<Quote>();
        if (body != null && body.get("data") instanceof List<?> rows) for (Object row : rows) {
            if (!(row instanceof Map<?, ?> r) || !ITEMS.containsKey(String.valueOf(r.get("masp")))
                    || !(r.get("giamua") instanceof Number buy) || !(r.get("giaban") instanceof Number sell)) continue;
            out.add(new Quote(ITEMS.get(String.valueOf(r.get("masp"))), perTael(buy), perTael(sell), updated(body.get("updateDate"), now), PriceMessages.PNJ));
        }
        if (out.isEmpty()) throw new IllegalStateException(PriceMessages.BAD_GOLD_DATA);
        return out;
    }

    private static BigDecimal perTael(Number thousandsPerMace) {
        return new BigDecimal(thousandsPerMace.toString()).multiply(BigDecimal.valueOf(PriceConstants.THOUSAND * PriceConstants.TAELS_TO_MACE));
    }

    /** Sáng sớm bảng giá vẫn là của hôm trước, nên phải nói đúng giờ PNJ cập nhật. */
    private static Instant updated(Object text, Instant now) {
        try {
            return LocalDateTime.parse(String.valueOf(text), PriceConstants.PNJ_TIME).atZone(PriceConstants.VIETNAM).toInstant();
        } catch (DateTimeParseException e) {
            return now;
        }
    }
}
