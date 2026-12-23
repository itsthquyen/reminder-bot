package vn.botnhacviec.marketprice.dto;

import vn.botnhacviec.marketprice.constants.PriceItem;

import java.math.BigDecimal;

/** Giá đang nói tới và phép đổi tiền gần nhất, ghi thành một dòng để nhớ trong ngữ cảnh. */
public record PriceTalk(PriceItem item, BigDecimal amount, boolean sellSide, boolean rounded) {

    public static PriceTalk of(PriceItem item) {
        return new PriceTalk(item, null, false, false);
    }

    public PriceTalk item(PriceItem other) {
        return new PriceTalk(other, amount, sellSide, rounded);
    }

    public PriceTalk amount(BigDecimal value) {
        return new PriceTalk(item, value, sellSide, rounded);
    }

    public PriceTalk side(boolean sell) {
        return new PriceTalk(item, amount, sell, rounded);
    }

    public PriceTalk round() {
        return new PriceTalk(item, amount, sellSide, true);
    }

    public String encode() {
        return item.name() + "|" + (amount == null ? "" : amount.toPlainString()) + "|" + sellSide + "|" + rounded;
    }

    public static PriceTalk decode(String text) {
        String[] p = text.split("\\|", -1);
        return new PriceTalk(PriceItem.valueOf(p[0]), p[1].isEmpty() ? null : new BigDecimal(p[1]), Boolean.parseBoolean(p[2]), Boolean.parseBoolean(p[3]));
    }
}
