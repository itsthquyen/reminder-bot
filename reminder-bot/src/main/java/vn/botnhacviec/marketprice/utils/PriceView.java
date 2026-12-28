package vn.botnhacviec.marketprice.utils;

import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.constants.PriceMessages;
import vn.botnhacviec.marketprice.dto.Quote;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Lời văn về giá. */
public final class PriceView {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    private PriceView() {
    }

    /** 25.480 đ; số nhỏ dưới 1.000 thì giữ phần lẻ, ví dụ yên Nhật 162,35 đ. */
    public static String money(BigDecimal amount) {
        BigDecimal shown = amount.setScale(amount.abs().compareTo(BigDecimal.valueOf(1000)) < 0 ? 2 : 0, RoundingMode.HALF_UP);
        shown = shown.signum() == 0 ? BigDecimal.ZERO : shown.stripTrailingZeros();
        String[] parts = shown.toPlainString().split("\\.");
        String whole = "%,d".formatted(Long.parseLong(parts[0])).replace(',', '.');
        return whole + (parts.length > 1 ? "," + parts[1] : "") + " đ";
    }

    public static String number(BigDecimal n) {
        BigDecimal shown = n.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        String[] parts = shown.toPlainString().split("\\.");
        return "%,d".formatted(Long.parseLong(parts[0])).replace(',', '.') + (parts.length > 1 ? "," + parts[1] : "");
    }

    /** Bốn số lẻ, cho tỷ lệ giữa hai ngoại tệ. */
    public static String precise(BigDecimal n) {
        return n.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    public static String moment(Instant at, ZoneId zone) {
        return MOMENT.format(LocalDateTime.ofInstant(at, zone));
    }

    public static String unit(PriceKind kind) {
        return kind == PriceKind.GOLD ? PriceMessages.PER_TAEL : kind == PriceKind.FUEL ? PriceMessages.PER_LITRE : "";
    }

    public static String quote(Quote q, ZoneId zone) {
        return PriceMessages.QUOTE.formatted(capital(q.item().label()), money(q.buy()), money(q.sell()), unit(q.item().kind()), q.source(),
                moment(q.at(), zone));
    }

    public static String capital(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** tăng 120 đ, giảm 1.500 đ hoặc không đổi. */
    public static String change(BigDecimal now, BigDecimal before) {
        int side = now.compareTo(before);
        return side == 0 ? PriceMessages.SAME : (side > 0 ? PriceMessages.UP : PriceMessages.DOWN).formatted(money(now.subtract(before).abs()));
    }
}
