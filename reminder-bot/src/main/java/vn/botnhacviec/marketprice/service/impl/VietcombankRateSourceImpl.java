package vn.botnhacviec.marketprice.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.marketprice.constants.PriceConstants;
import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.dto.Quote;
import vn.botnhacviec.marketprice.service.MarketPriceSource;

import java.io.StringReader;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

/** Bảng tỷ giá công khai của Vietcombank. Trang ghi rõ chỉ để tham khảo và tối đa một lần hỏi mỗi 5 phút. */
@Service
public class VietcombankRateSourceImpl implements MarketPriceSource {

    private static final String NO_PRICE = "-";

    private final RestClient http;
    private final TimeProvider time;
    private final String url;

    public VietcombankRateSourceImpl(RestClient.Builder builder, TimeProvider time,
                                     @Value("${app.prices.fx-url:https://portal.vietcombank.com.vn/Usercontrols/TVPortal.TyGia/pXML.aspx}") String url) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(PriceConstants.CONNECT_TIMEOUT).build());
        factory.setReadTimeout(PriceConstants.READ_TIMEOUT);
        this.http = builder.clone().requestFactory(factory).build();
        this.time = time;
        this.url = url;
    }

    @Override
    public PriceKind kind() {
        return PriceKind.FX;
    }

    @Override
    public boolean ready() {
        return !url.isBlank();
    }

    @Override
    public List<Quote> read() {
        return parse(http.get().uri(url).retrieve().body(String.class), time);
    }

    /** Tách riêng để kiểm tra được với dữ liệu hỏng. */
    public static List<Quote> parse(String xml, TimeProvider time) {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var rows = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml.strip()))).getElementsByTagName("Exrate");
            var out = new ArrayList<Quote>();
            for (int i = 0; i < rows.getLength(); i++) {
                var row = (Element) rows.item(i);
                String code = row.getAttribute("CurrencyCode").strip();
                var item = Arrays.stream(PriceItem.values()).filter(p -> p.kind() == PriceKind.FX && p.name().equals(code)).findFirst();
                // Vài ngoại tệ không có giá mua tiền mặt thì dùng giá mua chuyển khoản
                String buy = NO_PRICE.equals(row.getAttribute("Buy")) ? row.getAttribute("Transfer") : row.getAttribute("Buy");
                if (item.isPresent() && !NO_PRICE.equals(buy) && !NO_PRICE.equals(row.getAttribute("Sell")))
                    out.add(new Quote(item.get(), number(buy), number(row.getAttribute("Sell")), time.now(), PriceMessages.VIETCOMBANK));
            }
            if (out.isEmpty()) throw new IllegalStateException(PriceMessages.BAD_RATE_DATA);
            return out;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(PriceMessages.BAD_RATE_DATA, e);
        }
    }

    private static BigDecimal number(String text) {
        return new BigDecimal(text.replace(",", ""));
    }
}
