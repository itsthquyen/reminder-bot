package vn.botnhacviec.marketprice.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Giá vàng SJC qua VNAppMob. Tắt cho tới khi chủ bot tự đăng ký và đặt khóa GOLD_API_KEY. */
@Service
public class VnAppMobGoldSourceImpl implements MarketPriceSource {

    private final RestClient http;
    private final TimeProvider time;
    private final String url;
    private final String key;

    public VnAppMobGoldSourceImpl(RestClient.Builder builder, TimeProvider time,
                                  @Value("${app.prices.gold-url:https://api.vnappmob.com/api/v2/gold/sjc}") String url,
                                          @Value("${app.prices.gold-key:}") String key) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(PriceConstants.CONNECT_TIMEOUT).build());
        factory.setReadTimeout(PriceConstants.READ_TIMEOUT);
        this.http = builder.clone().requestFactory(factory).build();
        this.time = time;
        this.url = url;
        this.key = key;
    }

    @Override
    public PriceKind kind() {
        return PriceKind.GOLD;
    }

    @Override
    public boolean ready() {
        return !key.isBlank();
    }

    @Override
    public List<Quote> read() {
        Map<String, Object> body = http.get().uri(url).headers(h -> h.setBearerAuth(key)).retrieve().body(new ParameterizedTypeReference<>() {
        });
        if (body == null || !(body.get("results") instanceof List<?> results) || results.isEmpty()
                || !(results.getFirst() instanceof Map<?, ?> row)) throw new IllegalStateException(PriceMessages.BAD_GOLD_DATA);
        var out = new ArrayList<Quote>();
        add(out, PriceItem.SJC, row.get("buy_1l"), row.get("sell_1l"));
        add(out, PriceItem.RING, row.get("buy_nhan1c"), row.get("sell_nhan1c"));
        if (out.isEmpty()) throw new IllegalStateException(PriceMessages.BAD_GOLD_DATA);
        return out;
    }

    private void add(List<Quote> out, PriceItem item, Object buy, Object sell) {
        if (buy != null && sell != null) out.add(new Quote(item, new BigDecimal(buy.toString()), new BigDecimal(sell.toString()),
                time.now(), PriceMessages.VNAPPMOB));
    }
}
