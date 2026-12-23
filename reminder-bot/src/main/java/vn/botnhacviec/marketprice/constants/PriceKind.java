package vn.botnhacviec.marketprice.constants;

public enum PriceKind {
    GOLD("gold"),
    FX("fx"),
    FUEL("fuel");

    private final String code;

    PriceKind(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
